package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackExportRow;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformFeedbackCsvWriterTest {

    @Test
    void neutralizeFormulaPrefixesEveryDangerousLeadingCharacter() {
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("=1+1")).isEqualTo("'=1+1");
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("+54911")).isEqualTo("'+54911");
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("-2")).isEqualTo("'-2");
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("\tcmd")).isEqualTo("'\tcmd");
    }

    @Test
    void neutralizeFormulaLeavesHarmlessAndEmptyCellsUntouched() {
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("Hola = mundo")).isEqualTo("Hola = mundo");
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula("")).isEmpty();
        assertThat(PlatformFeedbackCsvWriter.neutralizeFormula(null)).isEmpty();
    }

    @Test
    void writeStartsWithUtf8BomAndHeaderRow() {
        byte[] csv = PlatformFeedbackCsvWriter.write(List.of());

        assertThat(csv).startsWith((byte) 0xEF, (byte) 0xBB, (byte) 0xBF);
        String text = new String(csv, 3, csv.length - 3, StandardCharsets.UTF_8);
        assertThat(text).startsWith("Id,Instituto,Ambiente,Estado,Enviado,Rol,Pantalla").endsWith("\r\n");
    }

    @Test
    void writeQuotesCellsWithCommasQuotesAndLineBreaksAndKeepsAccents() {
        PlatformFeedbackExportRow row = rowWithDetail("Dijo \"hola\", y\nseguió: ñandú");

        String text = new String(PlatformFeedbackCsvWriter.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(text).contains("\"Dijo \"\"hola\"\", y\nseguió: ñandú\"");
    }

    @Test
    void writeNeutralizesFormulaCellsAndTolerateNullColumns() {
        PlatformFeedbackExportRow row = new PlatformFeedbackExportRow(UUID.randomUUID(), "Norte", null, PlatformFeedbackStatus.NEW,
                Instant.parse("2026-12-10T15:00:00Z"), "docente", null, null, "=HYPERLINK(\"http://x\")", "+cmd", "-Ana", "@ana.example.org", null, null);

        String text = new String(PlatformFeedbackCsvWriter.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(text).contains("\"'=HYPERLINK(\"\"http://x\"\")\"", "\"'+cmd\"", "\"'-Ana\"", "\"'@ana.example.org\"");
    }

    private static PlatformFeedbackExportRow rowWithDetail(String detail) {
        return new PlatformFeedbackExportRow(UUID.randomUUID(), "Norte", "PROD", PlatformFeedbackStatus.SEEN, Instant.parse("2026-12-10T15:00:00Z"),
                "docente", "Notas", "/docente/notas", "Titulo", detail, "Ana", "ana@example.org", "1.0", "2.0");
    }
}
