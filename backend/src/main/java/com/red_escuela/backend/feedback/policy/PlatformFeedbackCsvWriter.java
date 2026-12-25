package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackExportRow;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class PlatformFeedbackCsvWriter {

    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final String LINE_BREAK = "\r\n";
    private static final String SEPARATOR = ",";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";
    private static final List<String> HEADERS = List.of("Id", "Instituto", "Ambiente", "Estado", "Enviado", "Rol", "Pantalla",
            "Patrón de pantalla", "Título", "Detalle", "Remitente", "Mail del remitente", "Versión de la app", "Versión del servidor");

    private PlatformFeedbackCsvWriter() {
    }

    public static byte[] write(List<PlatformFeedbackExportRow> rows) {
        StringBuilder csv = new StringBuilder(String.join(SEPARATOR, HEADERS)).append(LINE_BREAK);
        rows.forEach(row -> csv.append(lineOf(row)).append(LINE_BREAK));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.writeBytes(UTF8_BOM);
        output.writeBytes(csv.toString().getBytes(StandardCharsets.UTF_8));
        return output.toByteArray();
    }

    public static String neutralizeFormula(String cell) {
        if (cell == null || cell.isEmpty()) {
            return "";
        }
        boolean looksLikeFormula = FORMULA_PREFIXES.indexOf(cell.charAt(0)) >= 0;
        return looksLikeFormula ? "'" + cell : cell;
    }

    private static String lineOf(PlatformFeedbackExportRow row) {
        return Stream.of(
                        String.valueOf(row.id()), row.instituteName(), row.environment(), row.status().name(), String.valueOf(row.submittedAt()),
                        row.activeRole(), row.screenName(), row.screenPattern(), row.title(), row.detail(), row.reporterName(),
                        row.reporterEmail(), row.appVersion(), row.backendVersion())
                .map(PlatformFeedbackCsvWriter::quoted)
                .collect(Collectors.joining(SEPARATOR));
    }

    private static String quoted(String cell) {
        String safe = neutralizeFormula(cell);
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
