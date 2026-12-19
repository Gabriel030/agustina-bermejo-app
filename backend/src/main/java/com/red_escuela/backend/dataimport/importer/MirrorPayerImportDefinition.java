package com.red_escuela.backend.dataimport.importer;

import com.red_escuela.backend.billing.api.MirrorExternalPayerMark;
import com.red_escuela.backend.billing.api.MirrorExternalPayerRecorder;
import com.red_escuela.backend.dataimport.domain.ImportEntityType;
import com.red_escuela.backend.dataimport.entity.ImportRowError;
import com.red_escuela.backend.dataimport.specialist.ImportDocumentKey;
import com.red_escuela.backend.dataimport.specialist.ImportEntityDefinition;
import com.red_escuela.backend.dataimport.specialist.ImportReference;
import com.red_escuela.backend.dataimport.specialist.ImportRowReader;
import com.red_escuela.backend.dataimport.specialist.ImportValueParser;
import com.red_escuela.backend.shared.domain.DocumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class MirrorPayerImportDefinition implements ImportEntityDefinition {
    public static final List<String> COLUMNS = List.of("dni", "carrera", "pagaPorFuera");
    private static final String YES = "SI";
    private static final String NO = "NO";
    private static final String IMPORT_REASON = "Importación inicial: ya paga por fuera";
    private static final int PROGRAM_NAME_MAX_LENGTH = 255;

    private final MirrorExternalPayerRecorder recorder;

    public MirrorPayerImportDefinition(MirrorExternalPayerRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public ImportEntityType type() {
        return ImportEntityType.MIRROR_PAYERS;
    }

    @Override
    public List<String> columns() {
        return COLUMNS;
    }

    public static String keyOf(String personKey, String programName) {
        return personKey + "|" + ImportValueParser.cleanText(programName);
    }

    @Override
    public String naturalKey(Map<String, String> payload) {
        return keyOf(ImportDocumentKey.keyOf(payload), payload.get("carrera"));
    }

    @Override
    public Map<String, String> uniquenessValues(Map<String, String> payload) {
        return Map.of("mirrorPayer", naturalKey(payload));
    }

    @Override
    public List<ImportRowError> validateFormat(Map<String, String> payload) {
        ImportRowReader reader = new ImportRowReader(payload);
        reader.requiredText("dni", 20);
        if (reader.text("carrera").length() > PROGRAM_NAME_MAX_LENGTH) {
            reader.errors().add(new ImportRowError("carrera", "CARRERA_TOO_LONG", "El texto supera " + PROGRAM_NAME_MAX_LENGTH + " caracteres"));
        }
        String value = reader.requiredText("pagaPorFuera", 10);
        if (!value.isEmpty() && !isYes(value) && !isNo(value)) {
            reader.errors().add(new ImportRowError("pagaPorFuera", "PAGA_POR_FUERA_INVALID", "El valor debe ser SI o NO"));
        }
        return reader.errors();
    }

    @Override
    public List<ImportReference> references(Map<String, String> payload) {
        String personKey = ImportDocumentKey.keyOf(payload);
        List<ImportReference> references = new ArrayList<>();
        references.add(new ImportReference(ImportEntityType.PERSONS, personKey, "dni", "STUDENT_NOT_FOUND"));
        String programName = ImportValueParser.cleanText(payload.get("carrera"));
        if (!programName.isEmpty()) {
            references.add(new ImportReference(ImportEntityType.PROGRAM_ENROLLMENTS,
                    ProgramEnrollmentImportDefinition.keyOf(personKey, programName), "carrera", "PROGRAM_ENROLLMENT_NOT_FOUND"));
        }
        return references;
    }

    @Override
    public BaseCheck checkAgainstBase(Map<String, String> payload) {
        if (isNo(ImportValueParser.cleanText(payload.get("pagaPorFuera")))) {
            return new BaseCheck(true, List.of(new ImportRowError("pagaPorFuera", "NO_MARK_REQUIRED", "La fila indica NO: no se marca a nadie")));
        }
        if (!recorder.markingAvailable()) {
            return new BaseCheck(false, List.of(new ImportRowError("pagaPorFuera", "MARKING_NOT_AVAILABLE_IN_FULL_MODE",
                    "La facturación está en modo completo: no se puede marcar a quien paga por fuera")));
        }
        boolean exists = existsInBase(naturalKey(payload));
        return new BaseCheck(exists, exists
                ? List.of(new ImportRowError("pagaPorFuera", "MIRROR_PAYER_ALREADY_MARKED", "El alumno ya está marcado como que paga por fuera"))
                : List.of());
    }

    @Override
    public boolean existsInBase(String naturalKey) {
        String[] parts = naturalKey.split("\\|", 2);
        if (parts.length != 2) {
            return false;
        }
        return recorder.activeMarkExists(ImportDocumentKey.typeOfKey(parts[0]), ImportDocumentKey.numberOfKey(parts[0]), parts[1]);
    }

    @Override
    public void discard(Long entityId) {
        recorder.endMark(entityId);
    }

    @Override
    public Long record(Map<String, String> payload, Long institutionId) {
        DocumentType type = ImportDocumentKey.typeOf(payload).orElseThrow();
        return recorder.recordMark(new MirrorExternalPayerMark(type, ImportDocumentKey.numberOf(payload, type),
                ImportValueParser.cleanText(payload.get("carrera")), IMPORT_REASON));
    }

    private static boolean isYes(String value) {
        String normalized = value.toUpperCase(Locale.ROOT);
        return YES.equals(normalized) || "SÍ".equals(normalized);
    }

    private static boolean isNo(String value) {
        return NO.equals(value.toUpperCase(Locale.ROOT));
    }
}
