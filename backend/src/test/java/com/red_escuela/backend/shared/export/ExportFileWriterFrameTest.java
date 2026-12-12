package com.red_escuela.backend.shared.export;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExportFileWriterFrameTest {

    private final ExportFileWriter writer = new ExportFileWriter();

    private static byte[] png(int width, int height) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    private ExportFrame frame(List<ExportSigner> signers) throws Exception {
        return new ExportFrame("Instituto Santa Rosa", png(120, 60), "carrera=Teología; año=2026", "11/12/2026 21:05", signers);
    }

    private ExportTable table(int rows, ExportFrame frame) {
        List<List<String>> data = new ArrayList<>();
        for (int index = 0; index < rows; index++) {
            data.add(List.of("Apellido " + index, "Nombre " + index));
        }
        return new ExportTable("Matriz de estados por materia", List.of("Apellido", "Nombre"), data, frame);
    }

    private String pdfText(byte[] content) throws Exception {
        try (PDDocument document = Loader.loadPDF(content)) {
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void pdfShowsInstitutionTitleFiltersIssueTimeAndSignersWithTheirRoles() throws Exception {
        List<ExportSigner> signers = List.of(
                new ExportSigner("María Quiroga", "Representante legal", png(200, 80)),
                new ExportSigner("Pablo Ledesma", "Director", null));

        String text = pdfText(writer.write(table(5, frame(signers)), ExportFormat.PDF));

        assertThat(text).contains("Instituto Santa Rosa", "Matriz de estados por materia", "Filtros: carrera=Teología; año=2026",
                "Emitido: 11/12/2026 21:05", "María Quiroga", "Representante legal", "Pablo Ledesma", "Director");
    }

    @Test
    void pdfWithManyRowsRepeatsTheHeaderOnEveryPageAndSignsOnlyOnce() throws Exception {
        List<ExportSigner> signers = List.of(new ExportSigner("María Quiroga", "Representante legal", null));

        byte[] content = writer.write(table(120, frame(signers)), ExportFormat.PDF);

        try (PDDocument document = Loader.loadPDF(content)) {
            assertThat(document.getNumberOfPages()).isGreaterThan(2);
            PDFTextStripper stripper = new PDFTextStripper();
            int signedPages = 0;
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String pageText = stripper.getText(document);
                assertThat(pageText).contains("Instituto Santa Rosa");
                signedPages += pageText.contains("María Quiroga") ? 1 : 0;
            }
            assertThat(signedPages).isEqualTo(1);
        }
    }

    @Test
    void signersMoveToAnExtraPageWhenTheLastPageHasNoRoomForThem() throws Exception {
        List<ExportSigner> signers = List.of(new ExportSigner("María Quiroga", "Representante legal", null));
        boolean extraPageSeen = false;
        for (int rows = 20; rows <= 40 && !extraPageSeen; rows++) {
            int unsigned = pageCount(writer.write(table(rows, frame(List.of())), ExportFormat.PDF));
            byte[] signed = writer.write(table(rows, frame(signers)), ExportFormat.PDF);
            assertThat(pdfText(signed)).contains("María Quiroga");
            extraPageSeen = pageCount(signed) == unsigned + 1;
        }

        assertThat(extraPageSeen).isTrue();
    }

    private int pageCount(byte[] content) throws Exception {
        try (PDDocument document = Loader.loadPDF(content)) {
            return document.getNumberOfPages();
        }
    }

    @Test
    void spreadsheetStartsWithTheFrameLinesAndEndsWithTheSigners() throws Exception {
        List<ExportSigner> signers = List.of(new ExportSigner("María Quiroga", "Representante legal", null),
                new ExportSigner("Pablo Ledesma", "Director", null));

        byte[] content = writer.write(table(2, frame(signers)), ExportFormat.XLSX);

        Sheet sheet = new XSSFWorkbook(new ByteArrayInputStream(content)).getSheetAt(0);
        assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Instituto Santa Rosa");
        assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("Matriz de estados por materia");
        assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("Filtros: carrera=Teología; año=2026");
        assertThat(sheet.getRow(3).getCell(0).getStringCellValue()).isEqualTo("Emitido: 11/12/2026 21:05");
        assertThat(sheet.getRow(5).getCell(0).getStringCellValue()).isEqualTo("Apellido");
        assertThat(sheet.getRow(6).getCell(0).getStringCellValue()).isEqualTo("Apellido 0");
        List<String> tail = new ArrayList<>();
        for (int index = 8; index <= sheet.getLastRowNum(); index++) {
            if (sheet.getRow(index) != null) {
                tail.add(sheet.getRow(index).getCell(0).getStringCellValue());
            }
        }
        assertThat(tail).contains("María Quiroga", "Representante legal", "Pablo Ledesma", "Director");
    }

    @Test
    void tableWithoutFrameKeepsTheLayoutItAlwaysHad() throws Exception {
        Sheet sheet = new XSSFWorkbook(new ByteArrayInputStream(writer.write(table(1, null), ExportFormat.XLSX))).getSheetAt(0);

        assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Apellido");
        assertThat(sheet.getLastRowNum()).isEqualTo(1);
    }
}
