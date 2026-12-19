package com.red_escuela.backend.shared.export;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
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
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ExportFileWriter {

    private static final String CSV_BOM = "\uFEFF";
    private static final float PDF_MARGIN = 30;
    private static final float PDF_ROW_HEIGHT = 13;
    private static final float PDF_CELL_PADDING = 3;
    private static final float PDF_TITLE_SIZE = 13;
    private static final float PDF_TITLE_BLOCK = 34;
    private static final int PDF_WIDE_TABLE_COLUMNS = 8;
    private static final float PDF_FRAME_HEADER_BLOCK = 78;
    private static final float PDF_LOGO_HEIGHT = 40;
    private static final float PDF_SIGNATURE_BLOCK = 92;
    private static final float PDF_SIGNATURE_WIDTH = 150;
    private static final float PDF_SIGNATURE_IMAGE_HEIGHT = 40;

    public byte[] write(ExportTable table, ExportFormat format) {
        return switch (format) {
            case XLSX -> writeXlsx(table);
            case PDF -> writePdf(table);
            case CSV -> writeCsv(table);
        };
    }

    private byte[] writeCsv(ExportTable table) {
        StringBuilder csv = new StringBuilder(CSV_BOM);
        appendCsvRow(csv, table.headers());
        table.rows().forEach(row -> appendCsvRow(csv, row));
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void appendCsvRow(StringBuilder csv, List<String> values) {
        csv.append(values.stream().map(ExportFileWriter::csvCell).collect(Collectors.joining(","))).append("\r\n");
    }

    private static String csvCell(String value) {
        return "\"" + FormulaNeutralizer.neutralize(value).replace("\"", "\"\"") + "\"";
    }

    private byte[] writeXlsx(ExportTable table) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(table.title()));
            Font bold = workbook.createFont();
            bold.setBold(true);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(bold);
            ExportFrame frame = table.frame();
            int rowIndex = 0;
            if (frame != null) {
                rowIndex = writeXlsxFrameHeader(sheet, headerStyle, table, frame);
            }
            int headerRowIndex = rowIndex++;
            Row headerRow = sheet.createRow(headerRowIndex);
            for (int column = 0; column < table.headers().size(); column++) {
                var cell = headerRow.createCell(column);
                cell.setCellValue(table.headers().get(column));
                cell.setCellStyle(headerStyle);
            }
            for (List<String> values : table.rows()) {
                Row row = sheet.createRow(rowIndex++);
                for (int column = 0; column < values.size(); column++) {
                    row.createCell(column).setCellValue(FormulaNeutralizer.neutralize(values.get(column)));
                }
            }
            if (frame != null) {
                writeXlsxSigners(sheet, rowIndex + 1, frame);
            }
            sheet.createFreezePane(0, headerRowIndex + 1);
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

    private int writeXlsxFrameHeader(XSSFSheet sheet, CellStyle headerStyle, ExportTable table, ExportFrame frame) {
        int rowIndex = 0;
        var institution = sheet.createRow(rowIndex++).createCell(0);
        institution.setCellValue(FormulaNeutralizer.neutralize(frame.institutionName()));
        institution.setCellStyle(headerStyle);
        var title = sheet.createRow(rowIndex++).createCell(0);
        title.setCellValue(FormulaNeutralizer.neutralize(table.title()));
        title.setCellStyle(headerStyle);
        sheet.createRow(rowIndex++).createCell(0).setCellValue(FormulaNeutralizer.neutralize("Filtros: " + frame.filtersDescription()));
        sheet.createRow(rowIndex++).createCell(0).setCellValue(FormulaNeutralizer.neutralize("Emitido: " + frame.issuedAt()));
        return rowIndex + 1;
    }

    private void writeXlsxSigners(XSSFSheet sheet, int firstRowIndex, ExportFrame frame) {
        int rowIndex = firstRowIndex;
        for (ExportSigner signer : frame.signers()) {
            sheet.createRow(rowIndex++).createCell(0).setCellValue("______________________________");
            sheet.createRow(rowIndex++).createCell(0).setCellValue(FormulaNeutralizer.neutralize(signer.name()));
            sheet.createRow(rowIndex++).createCell(0).setCellValue(FormulaNeutralizer.neutralize(signer.role()));
            rowIndex++;
        }
    }

    private byte[] writePdf(ExportTable table) {
        try (PDDocument document = new PDDocument()) {
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDRectangle pageSize = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
            ExportFrame frame = table.frame();
            float headerBlock = frame == null ? PDF_TITLE_BLOCK : PDF_FRAME_HEADER_BLOCK;
            float fontSize = table.headers().size() > PDF_WIDE_TABLE_COLUMNS ? 6.5f : 8.5f;
            float columnWidth = (pageSize.getWidth() - 2 * PDF_MARGIN) / Math.max(1, table.headers().size());
            float usableHeight = pageSize.getHeight() - 2 * PDF_MARGIN - headerBlock;
            int rowsPerPage = Math.max(1, (int) (usableHeight / PDF_ROW_HEIGHT) - 1);
            int pageCount = Math.max(1, (table.rows().size() + rowsPerPage - 1) / rowsPerPage);
            boolean signed = frame != null && !frame.signers().isEmpty();
            int rowsOnLastPage = table.rows().size() - (pageCount - 1) * rowsPerPage;
            boolean signersFitOnLastPage = usableHeight - (rowsOnLastPage + 1) * PDF_ROW_HEIGHT >= PDF_SIGNATURE_BLOCK;
            PdfStyle style = new PdfStyle(pageSize, bold, regular, fontSize, columnWidth, headerBlock);
            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                int from = pageIndex * rowsPerPage;
                int to = Math.min(table.rows().size(), from + rowsPerPage);
                boolean lastPage = pageIndex == pageCount - 1;
                drawPage(document, style, table, from, to, signed && lastPage && signersFitOnLastPage);
            }
            if (signed && !signersFitOnLastPage) {
                drawPage(document, style, table, table.rows().size(), table.rows().size(), true);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el PDF", e);
        }
    }

    private record PdfStyle(PDRectangle pageSize, PDFont bold, PDFont regular, float fontSize, float columnWidth,
                            float headerBlock) {
    }

    private void drawPage(PDDocument document, PdfStyle style, ExportTable table, int from, int to,
                          boolean withSigners) throws IOException {
        PDPage page = new PDPage(style.pageSize());
        document.addPage(page);
        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            float y = style.pageSize().getHeight() - PDF_MARGIN;
            if (table.frame() == null) {
                drawText(content, style.bold(), PDF_TITLE_SIZE, PDF_MARGIN, y, table.title());
                y -= PDF_TITLE_BLOCK - PDF_ROW_HEIGHT;
            } else {
                drawFrameHeader(document, content, style, table, y);
                y -= style.headerBlock() - PDF_ROW_HEIGHT;
            }
            drawRow(content, style.bold(), style.fontSize(), style.columnWidth(), y, table.headers());
            y -= PDF_ROW_HEIGHT;
            for (int index = from; index < to; index++) {
                drawRow(content, style.regular(), style.fontSize(), style.columnWidth(), y, table.rows().get(index));
                y -= PDF_ROW_HEIGHT;
            }
            if (withSigners) {
                drawSigners(document, content, style, table.frame().signers());
            }
        }
    }

    private void drawFrameHeader(PDDocument document, PDPageContentStream content, PdfStyle style, ExportTable table,
                                 float top) throws IOException {
        ExportFrame frame = table.frame();
        float textX = PDF_MARGIN;
        if (frame.logoPng() != null) {
            PDImageXObject logo = PDImageXObject.createFromByteArray(document, frame.logoPng(), "logo");
            float width = logo.getWidth() * PDF_LOGO_HEIGHT / logo.getHeight();
            content.drawImage(logo, PDF_MARGIN, top - PDF_LOGO_HEIGHT + 8, width, PDF_LOGO_HEIGHT);
            textX = PDF_MARGIN + width + 12;
        }
        drawText(content, style.bold(), PDF_TITLE_SIZE, textX, top, frame.institutionName());
        drawText(content, style.bold(), PDF_TITLE_SIZE - 2, textX, top - 16, table.title());
        drawText(content, style.regular(), 8, textX, top - 29, "Filtros: " + frame.filtersDescription());
        drawText(content, style.regular(), 8, textX, top - 40, "Emitido: " + frame.issuedAt());
    }

    private void drawSigners(PDDocument document, PDPageContentStream content, PdfStyle style,
                             List<ExportSigner> signers) throws IOException {
        float slot = (style.pageSize().getWidth() - 2 * PDF_MARGIN) / signers.size();
        float lineY = PDF_MARGIN + 30;
        for (int index = 0; index < signers.size(); index++) {
            ExportSigner signer = signers.get(index);
            float x = PDF_MARGIN + index * slot + (slot - PDF_SIGNATURE_WIDTH) / 2;
            if (signer.signaturePng() != null) {
                PDImageXObject image = PDImageXObject.createFromByteArray(document, signer.signaturePng(), "signature" + index);
                float width = Math.min(PDF_SIGNATURE_WIDTH, image.getWidth() * PDF_SIGNATURE_IMAGE_HEIGHT / image.getHeight());
                content.drawImage(image, x + (PDF_SIGNATURE_WIDTH - width) / 2, lineY + 4, width, PDF_SIGNATURE_IMAGE_HEIGHT);
            }
            content.moveTo(x, lineY);
            content.lineTo(x + PDF_SIGNATURE_WIDTH, lineY);
            content.stroke();
            drawText(content, style.bold(), 8.5f, x, lineY - 11, fit(style.bold(), 8.5f, signer.name(), PDF_SIGNATURE_WIDTH));
            drawText(content, style.regular(), 8, x, lineY - 22, fit(style.regular(), 8, signer.role(), PDF_SIGNATURE_WIDTH));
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
