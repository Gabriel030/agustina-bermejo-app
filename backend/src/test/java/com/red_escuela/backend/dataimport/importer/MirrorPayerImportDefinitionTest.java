package com.red_escuela.backend.dataimport.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.billing.api.MirrorExternalPayerRecorder;
import com.red_escuela.backend.dataimport.entity.ImportRowError;
import com.red_escuela.backend.dataimport.specialist.ImportEntityDefinition.BaseCheck;
import com.red_escuela.backend.shared.domain.DocumentType;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("D-564")
class MirrorPayerImportDefinitionTest {
    private final MirrorExternalPayerRecorder recorder = mock(MirrorExternalPayerRecorder.class);
    private final MirrorPayerImportDefinition definition = new MirrorPayerImportDefinition(recorder);

    private static Map<String, String> row(String dni, String program, String paysExternally) {
        return Map.of("dni", dni, "carrera", program, "pagaPorFuera", paysExternally);
    }

    private static List<String> codes(List<ImportRowError> errors) {
        return errors.stream().map(ImportRowError::code).toList();
    }

    @Test
    void yesAndNoInAnyCaseAreValid() {
        assertThat(definition.validateFormat(row("30111222", "", "SI"))).isEmpty();
        assertThat(definition.validateFormat(row("30111222", "Tecnicatura", "si"))).isEmpty();
        assertThat(definition.validateFormat(row("30111222", "", "Sí"))).isEmpty();
        assertThat(definition.validateFormat(row("30111222", "", "no"))).isEmpty();
    }

    @Test
    void missingDocumentAndUnknownAnswerAreRejected() {
        assertThat(codes(definition.validateFormat(row("", "", "QUIZAS")))).containsExactlyInAnyOrder("DNI_REQUIRED", "PAGA_POR_FUERA_INVALID");
        assertThat(codes(definition.validateFormat(row("30111222", "", "")))).containsExactly("PAGA_POR_FUERA_REQUIRED");
    }

    @Test
    void naturalKeyJoinsTheDocumentAndTheOptionalProgram() {
        assertThat(definition.naturalKey(row("30.111.222", "", "SI"))).isEqualTo("DNI:30111222|");
        assertThat(definition.naturalKey(row("30111222", " Tecnicatura ", "SI"))).isEqualTo("DNI:30111222|Tecnicatura");
    }

    @Test
    void answeringNoNeverWritesAndNeverNeedsAvailableMarking() {
        BaseCheck check = definition.checkAgainstBase(row("30111222", "", "NO"));

        assertThat(check.keyExists()).isTrue();
        assertThat(codes(check.errors())).containsExactly("NO_MARK_REQUIRED");
    }

    @Test
    void answeringYesInFullModeIsRejected() {
        when(recorder.markingAvailable()).thenReturn(false);

        BaseCheck check = definition.checkAgainstBase(row("30111222", "", "SI"));

        assertThat(codes(check.errors())).containsExactly("MARKING_NOT_AVAILABLE_IN_FULL_MODE");
    }

    @Test
    void answeringYesForAnAlreadyMarkedStudentReportsItAsExisting() {
        when(recorder.markingAvailable()).thenReturn(true);
        when(recorder.activeMarkExists(DocumentType.DNI, "30111222", "")).thenReturn(true);

        BaseCheck check = definition.checkAgainstBase(row("30111222", "", "SI"));

        assertThat(check.keyExists()).isTrue();
        assertThat(codes(check.errors())).containsExactly("MIRROR_PAYER_ALREADY_MARKED");
    }
}
