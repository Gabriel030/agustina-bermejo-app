package com.red_escuela.backend.shared.export;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExportFileWriterTest {

    private final ExportFileWriter writer = new ExportFileWriter();

    private ExportTable table(List<List<String>> rows) {
        return new ExportTable("Padrón de alumnos", List.of("Apellido", "Nombre"), rows);
    }

    private Sheet firstSheet(byte[] content) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(content)).getSheetAt(0);
    }

    @Test
    void csvStartsWithTheByteOrderMarkAndQuotesEveryCell() {
        byte[] content = writer.write(table(List.of(List.of("Pérez, Ana", "dice \"hola\""))), ExportFormat.CSV);

        assertThat(new String(content, java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("\uFEFF\"Apellido\",\"Nombre\"\r\n\"Pérez, Ana\",\"dice \"\"hola\"\"\"\r\n");
    }

    @Test
    void csvNeutralizesCellsThatWouldRunAsFormulas() {
        byte[] content = writer.write(table(List.of(List.of("=1+1", "Ana"))), ExportFormat.CSV);

        assertThat(new String(content, java.nio.charset.StandardCharsets.UTF_8)).contains("\"'=1+1\"");
    }

    @Test
    void spreadsheetHasTheHeaderRowAndEveryDataRow() throws Exception {
        byte[] content = writer.write(table(List.of(List.of("Pérez", "Ana"), List.of("Gómez", "Luis"))), ExportFormat.XLSX);

        Sheet sheet = firstSheet(content);

        assertThat(sheet.getLastRowNum()).isEqualTo(2);
        assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Apellido");
        assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("Pérez");
        assertThat(sheet.getRow(2).getCell(1).getStringCellValue()).isEqualTo("Luis");
    }

    @Test
    void valuesStartingWithAFormulaTriggerAreWrittenAsTextWithAQuotePrefix() throws Exception {
        List<List<String>> rows = new ArrayList<>();
        for (String dangerous : List.of("=1+1", "+cmd", "-2+3", "@SUM(A1)", "\t=1", "\r=1")) {
            rows.add(List.of(dangerous, "Ana"));
        }

        Sheet sheet = firstSheet(writer.write(table(rows), ExportFormat.XLSX));

        for (int index = 0; index < rows.size(); index++) {
            var cell = sheet.getRow(index + 1).getCell(0);
            assertThat(cell.getCellType()).isEqualTo(CellType.STRING);
            assertThat(cell.getStringCellValue()).isEqualTo("'" + rows.get(index).get(0));
        }
    }

    @Test
    void ordinaryValuesAreWrittenUnchanged() throws Exception {
        Sheet sheet = firstSheet(writer.write(table(List.of(List.of("O'Brien", "Ana-María"))), ExportFormat.XLSX));

        assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("O'Brien");
        assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Ana-María");
    }

    @Test
    void pdfContainsTheTitleHeadersAndRows() throws Exception {
        byte[] content = writer.write(table(List.of(List.of("Pérez", "Ana"))), ExportFormat.PDF);

        try (var document = Loader.loadPDF(content)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Padrón de alumnos").contains("Apellido").contains("Pérez").contains("Ana");
        }
    }

    @Test
    void pdfSplitsLongListingsAcrossPagesAndSurvivesCharactersTheFontCannotEncode() throws Exception {
        List<List<String>> rows = new ArrayList<>();
        for (int index = 0; index < 120; index++) {
            rows.add(List.of("Apellido " + index, "Ana 中文"));
        }

        byte[] content = writer.write(table(rows), ExportFormat.PDF);

        try (var document = Loader.loadPDF(content)) {
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            assertThat(new PDFTextStripper().getText(document)).contains("Apellido 119");
        }
    }

    @Test
    void neutralizerLeavesEmptyAndNullValuesAsEmptyText() {
        assertThat(FormulaNeutralizer.neutralize(null)).isEmpty();
        assertThat(FormulaNeutralizer.neutralize("")).isEmpty();
        assertThat(FormulaNeutralizer.neutralize("Ana")).isEqualTo("Ana");
    }

    @Test
    void formatParsingIsCaseInsensitiveAndRejectsUnknownValues() {
        assertThat(ExportFormat.parse("XLSX")).isEqualTo(ExportFormat.XLSX);
        assertThat(ExportFormat.parse(" pdf ")).isEqualTo(ExportFormat.PDF);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> ExportFormat.parse("csv"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> ExportFormat.parse(null));
    }
}
