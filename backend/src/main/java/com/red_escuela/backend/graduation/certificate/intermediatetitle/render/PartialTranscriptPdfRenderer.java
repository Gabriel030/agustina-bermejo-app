package com.red_escuela.backend.graduation.certificate.intermediatetitle.render;

import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.engine.QrMatrixFactory;
import com.red_escuela.backend.graduation.certificate.engine.SignatorySnapshot;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptLine;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptSnapshot;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateVerificationUrl;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSString;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class PartialTranscriptPdfRenderer {

    public static final String ENGINE_VERSION = "1";
    public static final String HEADLINE = "ANALÍTICO PARCIAL";
    public static final String NOT_OFFICIAL_TITLE_LEGEND = "Este documento no reemplaza el título oficial";

    private static final String FONT_RESOURCE = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final float MARGIN = 50;
    private static final float ROW_HEIGHT = 16;
    private static final float BOTTOM_LIMIT = 60;
    private static final float FOOTER_HEIGHT = 250;
    private static final float QUIET_ZONE_MODULES = 2;
    private static final float QR_SIZE = 96;
    private static final float COLUMN_NAME = MARGIN;
    private static final float COLUMN_GRADE = 320;
    private static final float COLUMN_DATE = 375;
    private static final float COLUMN_CONDITION = 455;
    private static final float NAME_WIDTH = 260;

    private final QrMatrixFactory qrMatrixFactory;
    private final CertificateVerificationUrl certificateVerificationUrl;

    public PartialTranscriptPdfRenderer(QrMatrixFactory qrMatrixFactory, CertificateVerificationUrl certificateVerificationUrl) {
        this.qrMatrixFactory = qrMatrixFactory;
        this.certificateVerificationUrl = certificateVerificationUrl;
    }

    public byte[] render(PartialTranscriptSnapshot snapshot, CertificateCode code) {
        String verificationUrl = certificateVerificationUrl.of(code);
        try (PDDocument document = new PDDocument(); InputStream fontStream = PartialTranscriptPdfRenderer.class.getResourceAsStream(FONT_RESOURCE)) {
            PDFont font = PDType0Font.load(document, fontStream, true);
            PDRectangle size = PDRectangle.A4;
            List<String> intro = wrap(font, 11, size.getWidth() - 2 * MARGIN, introOf(snapshot));
            float firstTableTop = size.getHeight() - 130 - intro.size() * 16 - 24;
            float nextTableTop = size.getHeight() - 100;
            List<List<PartialTranscriptLine>> pages = paginate(snapshot.subjects(), firstTableTop, nextTableTop);
            for (int index = 0; index < pages.size(); index++) {
                PDPage page = new PDPage(size);
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    float tableTop = index == 0 ? firstTableTop : nextTableTop;
                    if (index == 0) {
                        drawFirstHeader(content, font, size, snapshot, intro);
                    } else {
                        centered(content, font, 10, snapshot.institutionName(), size.getWidth(), size.getHeight() - 50);
                        centered(content, font, 12, "Analítico parcial (continuación)", size.getWidth(), size.getHeight() - 70);
                    }
                    float tableEnd = drawTable(content, font, size, tableTop, pages.get(index));
                    if (index == pages.size() - 1) {
                        drawFooterBlock(content, font, size, snapshot, code, verificationUrl, tableEnd);
                    }
                    centered(content, font, 8, "Página " + (index + 1) + " de " + pages.size() + " - " + code.formatted(), size.getWidth(), 30);
                }
            }
            fixDocumentId(document, code);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el PDF del analítico parcial", e);
        }
    }

    private String introOf(PartialTranscriptSnapshot snapshot) {
        return "Se deja constancia de que " + snapshot.holderFullName() + ", " + snapshot.documentTypeLabel() + " "
                + snapshot.documentNumber() + ", alumno/a de la carrera " + snapshot.programName()
                + ", tiene aprobadas las siguientes materias correspondientes al título intermedio " + snapshot.titleName() + ":";
    }

    private List<List<PartialTranscriptLine>> paginate(List<PartialTranscriptLine> subjects, float firstTop, float nextTop) {
        List<List<PartialTranscriptLine>> pages = new ArrayList<>();
        List<PartialTranscriptLine> current = new ArrayList<>();
        float y = firstTop - ROW_HEIGHT;
        for (PartialTranscriptLine line : subjects) {
            if (y - ROW_HEIGHT < BOTTOM_LIMIT) {
                pages.add(current);
                current = new ArrayList<>();
                y = nextTop - ROW_HEIGHT;
            }
            current.add(line);
            y -= ROW_HEIGHT;
        }
        pages.add(current);
        if (y - FOOTER_HEIGHT < BOTTOM_LIMIT) {
            pages.add(new ArrayList<>());
        }
        return pages;
    }

    private void drawFirstHeader(PDPageContentStream content, PDFont font, PDRectangle size, PartialTranscriptSnapshot snapshot,
                                 List<String> intro) throws IOException {
        centered(content, font, 12, snapshot.institutionName(), size.getWidth(), size.getHeight() - 60);
        centered(content, font, 18, HEADLINE, size.getWidth(), size.getHeight() - 92);
        float y = size.getHeight() - 130;
        for (String line : intro) {
            text(content, font, 11, MARGIN, y, line);
            y -= 16;
        }
    }

    private float drawTable(PDPageContentStream content, PDFont font, PDRectangle size, float top,
                            List<PartialTranscriptLine> lines) throws IOException {
        text(content, font, 10, COLUMN_NAME, top, "Materia");
        text(content, font, 10, COLUMN_GRADE, top, "Nota");
        text(content, font, 10, COLUMN_DATE, top, "Fecha");
        text(content, font, 10, COLUMN_CONDITION, top, "Condición");
        content.moveTo(MARGIN, top - 4);
        content.lineTo(size.getWidth() - MARGIN, top - 4);
        content.stroke();
        float y = top - ROW_HEIGHT - 2;
        for (PartialTranscriptLine line : lines) {
            text(content, font, 10, COLUMN_NAME, y, fit(font, 10, NAME_WIDTH, line.subjectName()));
            text(content, font, 10, COLUMN_GRADE, y, line.grade() == null ? "-" : decimal(line.grade()));
            text(content, font, 10, COLUMN_DATE, y, line.approvedOn() == null ? "-" : line.approvedOn().format(DATE_FORMAT));
            text(content, font, 10, COLUMN_CONDITION, y, line.condition().label());
            y -= ROW_HEIGHT;
        }
        return y;
    }

    private void drawFooterBlock(PDPageContentStream content, PDFont font, PDRectangle size, PartialTranscriptSnapshot snapshot,
                                 CertificateCode code, String verificationUrl, float tableEnd) throws IOException {
        float y = tableEnd - 14;
        text(content, font, 11, MARGIN, y, "Materias aprobadas del título: " + snapshot.subjects().size());
        y -= 16;
        if (snapshot.resolution() != null) {
            for (String line : wrap(font, 11, size.getWidth() - 2 * MARGIN, "Resolución oficial del título: " + snapshot.resolution())) {
                text(content, font, 11, MARGIN, y, line);
                y -= 16;
            }
        }
        text(content, font, 11, MARGIN, y, "Emitido el " + snapshot.issuedOn().format(DATE_FORMAT) + ".");
        y -= 16;
        text(content, font, 11, MARGIN, y, NOT_OFFICIAL_TITLE_LEGEND + ".");
        float qrBottom = BOTTOM_LIMIT + 20;
        drawQr(content, MARGIN, qrBottom, verificationUrl);
        float textX = MARGIN + QR_SIZE + 16;
        text(content, font, 8, textX, qrBottom + 80, "Código de verificación");
        text(content, font, 10, textX, qrBottom + 66, code.formatted());
        text(content, font, 7, textX, qrBottom + 52, "Verificar en: " + verificationUrl);
        float signatoryX = textX;
        float signatoryY = qrBottom + 24;
        for (SignatorySnapshot signatory : snapshot.signatories()) {
            content.moveTo(signatoryX, signatoryY + 10);
            content.lineTo(signatoryX + 150, signatoryY + 10);
            content.stroke();
            text(content, font, 9, signatoryX, signatoryY, signatory.name());
            text(content, font, 7, signatoryX, signatoryY - 10, signatory.title());
            signatoryX += 170;
        }
    }

    private void drawQr(PDPageContentStream content, float x, float y, String verificationUrl) throws IOException {
        boolean[][] modules = qrMatrixFactory.create(verificationUrl);
        float totalModules = modules.length + 2 * QUIET_ZONE_MODULES;
        float module = QR_SIZE / totalModules;
        content.setNonStrokingColor(1f);
        content.addRect(x, y, module * totalModules, module * totalModules);
        content.fill();
        content.setNonStrokingColor(0f);
        for (int row = 0; row < modules.length; row++) {
            for (int column = 0; column < modules[row].length; column++) {
                if (modules[row][column]) {
                    content.addRect(x + (column + QUIET_ZONE_MODULES) * module,
                            y + (modules.length - 1 - row + QUIET_ZONE_MODULES) * module, module, module);
                }
            }
        }
        content.fill();
    }

    private String decimal(BigDecimal value) {
        return value.toPlainString().replace('.', ',');
    }

    private void fixDocumentId(PDDocument document, CertificateCode code) {
        try {
            COSString id = new COSString(MessageDigest.getInstance("MD5").digest(code.value().getBytes(StandardCharsets.UTF_8)));
            COSArray ids = new COSArray();
            ids.add(id);
            ids.add(id);
            document.getDocument().getTrailer().setItem(COSName.ID, ids);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 no disponible", e);
        }
    }

    private void centered(PDPageContentStream content, PDFont font, float fontSize, String value, float pageWidth, float y)
            throws IOException {
        String safe = encodable(font, value);
        float width = font.getStringWidth(safe) / 1000 * fontSize;
        text(content, font, fontSize, (pageWidth - width) / 2, y, safe);
    }

    private void text(PDPageContentStream content, PDFont font, float fontSize, float x, float y, String value) throws IOException {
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
