package com.red_escuela.backend.shared.export;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@Component
public class ExportFileWriter {

    private static final float PDF_MARGIN = 30;
    private static final float PDF_ROW_HEIGHT = 13;
    private static final float PDF_CELL_PADDING = 3;
    private static final float PDF_TITLE_SIZE = 13;
    private static final float PDF_TITLE_BLOCK = 34;
    private static final int PDF_WIDE_TABLE_COLUMNS = 8;

    public byte[] write(ExportTable table, ExportFormat format) {
        return format == ExportFormat.XLSX ? writeXlsx(table) : writePdf(table);
    }

    private byte[] writeXlsx(ExportTable table) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(table.title()));
            Font bold = workbook.createFont();
            bold.setBold(true);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(bold);
            Row headerRow = sheet.createRow(0);
            for (int column = 0; column < table.headers().size(); column++) {
                var cell = headerRow.createCell(column);
                cell.setCellValue(table.headers().get(column));
                cell.setCellStyle(headerStyle);
            }
            for (int rowIndex = 0; rowIndex < table.rows().size(); rowIndex++) {
                Row row = sheet.createRow(rowIndex + 1);
                List<String> values = table.rows().get(rowIndex);
                for (int column = 0; column < values.size(); column++) {
                    row.createCell(column).setCellValue(FormulaNeutralizer.neutralize(values.get(column)));
                }
            }
            sheet.createFreezePane(0, 1);
            for (int column = 0; column < table.headers().size(); column++) {
                sheet.setColumnWidth(column, 22 * 256);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el archivo Excel", e);
        }
    }

    private byte[] writePdf(ExportTable table) {
        try (PDDocument document = new PDDocument()) {
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDRectangle pageSize = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
            float fontSize = table.headers().size() > PDF_WIDE_TABLE_COLUMNS ? 6.5f : 8.5f;
            float columnWidth = (pageSize.getWidth() - 2 * PDF_MARGIN) / Math.max(1, table.headers().size());
            int rowsPerPage = Math.max(1, (int) ((pageSize.getHeight() - 2 * PDF_MARGIN - PDF_TITLE_BLOCK) / PDF_ROW_HEIGHT) - 1);
            int pageCount = Math.max(1, (table.rows().size() + rowsPerPage - 1) / rowsPerPage);
            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                int from = pageIndex * rowsPerPage;
                int to = Math.min(table.rows().size(), from + rowsPerPage);
                drawPage(document, pageSize, bold, regular, fontSize, columnWidth, table, from, to);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el PDF", e);
        }
    }

    private void drawPage(PDDocument document, PDRectangle pageSize, PDFont bold, PDFont regular, float fontSize,
                          float columnWidth, ExportTable table, int from, int to) throws IOException {
        PDPage page = new PDPage(pageSize);
        document.addPage(page);
        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            float y = pageSize.getHeight() - PDF_MARGIN;
            drawText(content, bold, PDF_TITLE_SIZE, PDF_MARGIN, y, table.title());
            y -= PDF_TITLE_BLOCK - PDF_ROW_HEIGHT;
            drawRow(content, bold, fontSize, columnWidth, y, table.headers());
            y -= PDF_ROW_HEIGHT;
            for (int index = from; index < to; index++) {
                drawRow(content, regular, fontSize, columnWidth, y, table.rows().get(index));
                y -= PDF_ROW_HEIGHT;
            }
        }
    }

    private void drawRow(PDPageContentStream content, PDFont font, float fontSize, float columnWidth, float y,
                         List<String> values) throws IOException {
        float x = PDF_MARGIN;
        for (String value : values) {
            drawText(content, font, fontSize, x, y, fit(font, fontSize, value, columnWidth - PDF_CELL_PADDING));
            x += columnWidth;
        }
    }

    private void drawText(PDPageContentStream content, PDFont font, float size, float x, float y, String text)
            throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(printable(font, text));
        content.endText();
    }

    private String fit(PDFont font, float fontSize, String text, float maxWidth) throws IOException {
        String value = printable(font, text);
        if (widthOf(font, fontSize, value) <= maxWidth) {
            return value;
        }
        String trimmed = value;
        while (!trimmed.isEmpty() && widthOf(font, fontSize, trimmed + "...") > maxWidth) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "...";
    }

    private float widthOf(PDFont font, float fontSize, String text) throws IOException {
        return font.getStringWidth(text) / 1000 * fontSize;
    }

    private String printable(PDFont font, String text) throws IOException {
        if (text == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            result.append(isEncodable(font, character) ? character : '?');
        }
        return result.toString();
    }

    private boolean isEncodable(PDFont font, char character) throws IOException {
        try {
            font.encode(String.valueOf(character));
            return character >= ' ';
        } catch (IllegalArgumentException notEncodable) {
            return false;
        }
    }
}
