package com.red_escuela.backend.graduation.certificate.report.render;

import com.red_escuela.backend.graduation.api.ReportDocument;
import com.red_escuela.backend.graduation.api.ReportSignatoryView;
import com.red_escuela.backend.graduation.certificate.engine.CertificateAssets;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReportPdfRenderer {

    private static final String FONT_RESOURCE = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final float MARGIN = 40;
    private static final float ROW_HEIGHT = 14;
    private static final float BOTTOM_LIMIT = 64;
    private static final float SIGNERS_BLOCK = 100;
    private static final float CELL_PADDING = 4;
    private static final float FILTER_LINE = 11;
    private static final float CONTINUATION_TOP = 96;
    private static final float FIRST_PAGE_FIXED = 128;
    private static final float TABLE_FONT = 9;
    private static final float SIGNATURE_WIDTH = 170;

    public byte[] render(ReportDocument document, CertificateAssets assets) {
        try (PDDocument pdf = new PDDocument(); InputStream fontStream = ReportPdfRenderer.class.getResourceAsStream(FONT_RESOURCE)) {
            PDFont font = PDType0Font.load(pdf, fontStream, true);
            PDRectangle size = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
            String institute = instituteOf(document, assets);
            String title = document.title();
            List<String> filterLines = wrap(font, 9, size.getWidth() - 2 * MARGIN, "Filtros: " + blankToDash(document.filtersDescription()));
            float firstTop = size.getHeight() - FIRST_PAGE_FIXED - filterLines.size() * FILTER_LINE;
            float nextTop = size.getHeight() - CONTINUATION_TOP;
            boolean signed = !document.signers().isEmpty();
            List<List<List<String>>> pages = paginate(document.rows(), firstTop, nextTop, signed);
            float columnWidth = (size.getWidth() - 2 * MARGIN) / Math.max(1, document.headers().size());
            for (int index = 0; index < pages.size(); index++) {
                PDPage page = new PDPage(size);
                pdf.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
                    float top = index == 0 ? firstTop : nextTop;
                    if (index == 0) {
                        drawFirstHeader(pdf, content, font, size, institute, title, filterLines, document.issuedAt(), assets);
                    } else {
                        drawContinuationHeader(content, font, size, institute, title);
                    }
                    drawTable(content, font, size, top, columnWidth, document.headers(), pages.get(index));
                    if (signed && index == pages.size() - 1) {
                        drawSigners(pdf, content, font, size, document.signers());
                    }
                    drawFooter(content, font, size, index + 1, pages.size(), assets);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            pdf.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el PDF del reporte", e);
        }
    }

    private List<List<List<String>>> paginate(List<List<String>> rows, float firstTop, float nextTop, boolean signed) {
        List<List<List<String>>> pages = new ArrayList<>();
        List<List<String>> current = new ArrayList<>();
        float y = firstTop - ROW_HEIGHT - 2;
        for (List<String> row : rows) {
            if (y - ROW_HEIGHT < BOTTOM_LIMIT) {
                pages.add(current);
                current = new ArrayList<>();
                y = nextTop - ROW_HEIGHT - 2;
            }
            current.add(row);
            y -= ROW_HEIGHT;
        }
        pages.add(current);
        if (signed && y - SIGNERS_BLOCK < BOTTOM_LIMIT) {
            pages.add(new ArrayList<>());
        }
        return pages;
    }

    private String instituteOf(ReportDocument document, CertificateAssets assets) {
        String custom = assets.texts().instituteName();
        return custom == null || custom.isBlank() ? blankToDash(document.fallbackInstitutionName()) : custom;
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private void drawFirstHeader(PDDocument pdf, PDPageContentStream content, PDFont font, PDRectangle size, String institute,
                                 String title, List<String> filterLines, String issuedAt, CertificateAssets assets) throws IOException {
        drawImage(pdf, content, assets.logo(), MARGIN, size.getHeight() - 90, 56, 56);
        centered(content, font, 12, institute, size.getWidth(), size.getHeight() - 52);
        centered(content, font, 17, title, size.getWidth(), size.getHeight() - 82);
        float y = size.getHeight() - 112;
        for (String line : filterLines) {
            text(content, font, 9, MARGIN, y, line);
            y -= FILTER_LINE;
        }
        text(content, font, 9, MARGIN, y, "Emitido: " + issuedAt);
    }

    private void drawContinuationHeader(PDPageContentStream content, PDFont font, PDRectangle size, String institute,
                                        String title) throws IOException {
        centered(content, font, 10, institute, size.getWidth(), size.getHeight() - 46);
        centered(content, font, 12, title + " (continuación)", size.getWidth(), size.getHeight() - 66);
    }

    private void drawTable(PDPageContentStream content, PDFont font, PDRectangle size, float top, float columnWidth,
                           List<String> headers, List<List<String>> rows) throws IOException {
        drawRow(content, font, TABLE_FONT, columnWidth, top, headers);
        content.moveTo(MARGIN, top - 4);
        content.lineTo(size.getWidth() - MARGIN, top - 4);
        content.stroke();
        float y = top - ROW_HEIGHT - 2;
        for (List<String> row : rows) {
            drawRow(content, font, TABLE_FONT, columnWidth, y, row);
            y -= ROW_HEIGHT;
        }
    }

    private void drawRow(PDPageContentStream content, PDFont font, float fontSize, float columnWidth, float y,
                         List<String> values) throws IOException {
        float x = MARGIN;
        for (String value : values) {
            text(content, font, fontSize, x, y, fit(font, fontSize, columnWidth - CELL_PADDING, value == null ? "" : value));
            x += columnWidth;
        }
    }

    private void drawSigners(PDDocument pdf, PDPageContentStream content, PDFont font, PDRectangle size,
                             List<ReportSignatoryView> signers) throws IOException {
        float slot = (size.getWidth() - 2 * MARGIN) / signers.size();
        float lineY = BOTTOM_LIMIT + 34;
        for (int index = 0; index < signers.size(); index++) {
            ReportSignatoryView signer = signers.get(index);
            float x = MARGIN + index * slot + (slot - SIGNATURE_WIDTH) / 2;
            drawImage(pdf, content, signer.signaturePng(), x + 30, lineY + 4, 110, 36);
            content.moveTo(x, lineY);
            content.lineTo(x + SIGNATURE_WIDTH, lineY);
            content.stroke();
            text(content, font, 9, x, lineY - 12, fit(font, 9, SIGNATURE_WIDTH, signer.name()));
            text(content, font, 8, x, lineY - 23, fit(font, 8, SIGNATURE_WIDTH, signer.role()));
        }
    }

    private void drawFooter(PDPageContentStream content, PDFont font, PDRectangle size, int page, int total,
                            CertificateAssets assets) throws IOException {
        String legend = assets.texts().legend();
        if (legend != null && !legend.isBlank()) {
            centered(content, font, 7, fit(font, 7, size.getWidth() - 2 * MARGIN, legend), size.getWidth(), 40);
        }
        centered(content, font, 8, "Página " + page + " de " + total, size.getWidth(), 26);
    }

    private void drawImage(PDDocument pdf, PDPageContentStream content, byte[] image, float x, float y, float width, float height) {
        if (image == null) {
            return;
        }
        try {
            content.drawImage(PDImageXObject.createFromByteArray(pdf, image, "report-image"), x, y, width, height);
        } catch (IOException | IllegalArgumentException e) {
            return;
        }
    }

    private void centered(PDPageContentStream content, PDFont font, float fontSize, String value, float pageWidth, float y)
            throws IOException {
        String safe = encodable(font, value);
        float width = font.getStringWidth(safe) / 1000 * fontSize;
        text(content, font, fontSize, (pageWidth - width) / 2, y, safe);
    }

    private void text(PDPageContentStream content, PDFont font, float fontSize, float x, float y, String value)
            throws IOException {
        content.beginText();
        content.setFont(font, fontSize);
        content.newLineAtOffset(x, y);
        content.showText(encodable(font, value));
        content.endText();
    }

    private String fit(PDFont font, float fontSize, float maxWidth, String value) throws IOException {
        String safe = encodable(font, value);
        if (font.getStringWidth(safe) / 1000 * fontSize <= maxWidth) {
            return safe;
        }
        String trimmed = safe;
        while (!trimmed.isEmpty() && font.getStringWidth(trimmed + "...") / 1000 * fontSize > maxWidth) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "...";
    }

    private List<String> wrap(PDFont font, float fontSize, float maxWidth, String value) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : encodable(font, value).split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (!current.isEmpty() && font.getStringWidth(candidate) / 1000 * fontSize > maxWidth) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private String encodable(PDFont font, String value) {
        StringBuilder safe = new StringBuilder();
        value.codePoints().forEach(codePoint -> {
            String character = new String(Character.toChars(codePoint));
            try {
                font.encode(character);
                safe.append(character);
            } catch (IOException | IllegalArgumentException e) {
                safe.append('?');
            }
        });
        return safe.toString();
    }
}
