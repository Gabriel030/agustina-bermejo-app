package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.academicstructure.api.CourseSectionView;
import com.red_escuela.backend.academicstructure.api.ProgramSectionView;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.api.SectionInstructorFinder;
import com.red_escuela.backend.academicstructure.api.SectionInstructorView;
import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;
import com.red_escuela.backend.attendance.dto.ClassBookEntryResponse;
import com.red_escuela.backend.attendance.dto.ExportedAttendanceFile;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ClassBookExporter {

    private static final String TITLE = "Libro de temas";
    private static final List<String> HEADERS =
            List.of("Fecha", "Horario", "Aula", "Docente", "Estado", "Tema", "Observaciones");
    private static final float[] PDF_COLUMN_WIDTHS = {58, 72, 56, 112, 62, 250, 152};
    private static final float PDF_MARGIN = 40;
    private static final float PDF_FONT_SIZE = 9;
    private static final float PDF_LINE_HEIGHT = 11;
    private static final float PDF_CELL_PADDING = 3;
    private static final float PDF_SIGNATURE_BLOCK_HEIGHT = 90;

    private final SectionFinder sectionFinder;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final SectionInstructorFinder sectionInstructorFinder;
    private final ClassBookReader classBookReader;

    public ClassBookExporter(SectionFinder sectionFinder, AcademicReferenceFinder academicReferenceFinder,
                             SectionInstructorFinder sectionInstructorFinder, ClassBookReader classBookReader) {
        this.sectionFinder = sectionFinder;
        this.academicReferenceFinder = academicReferenceFinder;
        this.sectionInstructorFinder = sectionInstructorFinder;
        this.classBookReader = classBookReader;
    }

    private record Header(String sectionName, String subjectName, String period, String instructors) {
        List<String> lines() {
            return List.of("Comisión: " + sectionName, "Materia: " + subjectName,
                    "Período: " + period, "Docentes: " + instructors);
        }
    }

    @Transactional(readOnly = true)
    public ExportedAttendanceFile export(ClassBookSectionKind kind, Long sectionId, String format) {
        Header header = headerOf(kind, sectionId);
        List<List<String>> rows = classBookReader.readAll(kind, sectionId).stream().map(this::rowOf).toList();
        if ("xlsx".equalsIgnoreCase(format)) {
            return new ExportedAttendanceFile(xlsx(header, rows), "libro-de-temas.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }
        return new ExportedAttendanceFile(pdf(header, rows), "libro-de-temas.pdf", "application/pdf");
    }

    private Header headerOf(ClassBookSectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> {
                ProgramSectionView section = sectionFinder.findProgramSection(sectionId);
                yield new Header(section.name(), academicReferenceFinder.findSubject(section.subjectId()).getName(),
                        academicReferenceFinder.findTerm(section.termId()).getDescription(),
                        instructorNames(sectionInstructorFinder.findProgramSectionInstructors(sectionId)));
            }
            case COURSE -> {
                CourseSectionView section = sectionFinder.findCourseSection(sectionId);
                yield new Header(section.name(),
                        academicReferenceFinder.findCourseSubject(section.courseSubjectId()).getName(),
                        academicReferenceFinder.findTerm(section.termId()).getDescription(),
                        instructorNames(sectionInstructorFinder.findCourseSectionInstructors(sectionId)));
            }
        };
    }

    private String instructorNames(List<SectionInstructorView> instructors) {
        return instructors.stream().map(SectionInstructorView::fullName).collect(Collectors.joining(", "));
    }

    private List<String> rowOf(ClassBookEntryResponse entry) {
        return List.of(
                entry.classDate().toString(), scheduleOf(entry), valueOrDash(entry.classroom()),
                entry.instructorName(), statusLabel(entry), topicLabel(entry), valueOrDash(entry.observations()));
    }

    private String scheduleOf(ClassBookEntryResponse entry) {
        if (entry.startTime() == null || entry.endTime() == null) {
            return "-";
        }
        return entry.startTime() + " a " + entry.endTime();
    }

    private String statusLabel(ClassBookEntryResponse entry) {
        return switch (entry.status()) {
            case "HELD" -> "Dictada";
            case "CANCELED" -> "Cancelada";
            default -> "Programada";
        };
    }

    private String topicLabel(ClassBookEntryResponse entry) {
        if (entry.canceled()) {
            return "Clase cancelada";
        }
        return entry.withoutTopic() ? "(sin tema)" : entry.topic();
    }

    private String valueOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private byte[] xlsx(Header header, List<List<String>> rows) {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet(TITLE);
            Font bold = workbook.createFont();
            bold.setBold(true);
            CellStyle boldStyle = workbook.createCellStyle();
            boldStyle.setFont(bold);
            CellStyle wrapStyle = workbook.createCellStyle();
            wrapStyle.setWrapText(true);
            wrapStyle.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.TOP);
            int rowIndex = 0;
            var titleCell = sheet.createRow(rowIndex++).createCell(0);
            titleCell.setCellValue(TITLE);
            titleCell.setCellStyle(boldStyle);
            for (String line : header.lines()) {
                sheet.createRow(rowIndex++).createCell(0).setCellValue(line);
            }
            rowIndex++;
            var headerRow = sheet.createRow(rowIndex++);
            for (int c = 0; c < HEADERS.size(); c++) {
                var cell = headerRow.createCell(c);
                cell.setCellValue(HEADERS.get(c));
                cell.setCellStyle(boldStyle);
            }
            for (List<String> values : rows) {
                var row = sheet.createRow(rowIndex++);
                for (int c = 0; c < values.size(); c++) {
                    var cell = row.createCell(c);
                    cell.setCellValue(values.get(c));
                    cell.setCellStyle(wrapStyle);
                }
            }
            rowIndex += 2;
            sheet.createRow(rowIndex++).createCell(0).setCellValue("Firma del docente: ______________________");
            sheet.createRow(rowIndex).createCell(0).setCellValue("Firma de Dirección: ______________________");
            int[] widths = {12, 14, 12, 26, 12, 60, 40};
            for (int c = 0; c < widths.length; c++) {
                sheet.setColumnWidth(c, widths[c] * 256);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el XLSX del libro de temas", e);
        }
    }

    private byte[] pdf(Header header, List<List<String>> rows) {
        try (PDDocument document = new PDDocument()) {
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDRectangle pageSize = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
            PdfCursor cursor = new PdfCursor(document, pageSize, bold, regular);
            cursor.newPage();
            cursor.text(bold, 14, TITLE);
            cursor.advance(18);
            for (String line : header.lines()) {
                cursor.text(regular, PDF_FONT_SIZE + 1, line);
                cursor.advance(PDF_LINE_HEIGHT + 2);
            }
            cursor.advance(8);
            cursor.tableHeader();
            for (List<String> row : rows) {
                cursor.tableRow(row);
            }
            cursor.signatureBlock();
            cursor.close();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el PDF del libro de temas", e);
        }
    }

    private static final class PdfCursor {
        private final PDDocument document;
        private final PDRectangle pageSize;
        private final PDFont bold;
        private final PDFont regular;
        private PDPageContentStream content;
        private float y;

        PdfCursor(PDDocument document, PDRectangle pageSize, PDFont bold, PDFont regular) {
            this.document = document;
            this.pageSize = pageSize;
            this.bold = bold;
            this.regular = regular;
        }

        void newPage() throws IOException {
            close();
            PDPage page = new PDPage(pageSize);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = pageSize.getHeight() - PDF_MARGIN;
        }

        void close() throws IOException {
            if (content != null) {
                content.close();
                content = null;
            }
        }

        void advance(float delta) {
            y -= delta;
        }

        void text(PDFont font, float size, String value) throws IOException {
            drawAt(PDF_MARGIN, font, size, value);
        }

        void tableHeader() throws IOException {
            float x = PDF_MARGIN;
            for (int c = 0; c < HEADERS.size(); c++) {
                drawAt(x, bold, PDF_FONT_SIZE, HEADERS.get(c));
                x += PDF_COLUMN_WIDTHS[c];
            }
            y -= PDF_LINE_HEIGHT + 4;
        }

        void tableRow(List<String> values) throws IOException {
            List<List<String>> wrapped = new ArrayList<>();
            int lines = 1;
            for (int c = 0; c < values.size(); c++) {
                List<String> cellLines = wrap(values.get(c), PDF_COLUMN_WIDTHS[c] - 2 * PDF_CELL_PADDING);
                wrapped.add(cellLines);
                lines = Math.max(lines, cellLines.size());
            }
            float rowHeight = lines * PDF_LINE_HEIGHT + 4;
            if (y - rowHeight < PDF_MARGIN) {
                newPage();
                tableHeader();
            }
            float x = PDF_MARGIN;
            for (int c = 0; c < wrapped.size(); c++) {
                float lineY = y;
                for (String line : wrapped.get(c)) {
                    drawAt(x, regular, PDF_FONT_SIZE, line, lineY);
                    lineY -= PDF_LINE_HEIGHT;
                }
                x += PDF_COLUMN_WIDTHS[c];
            }
            y -= rowHeight;
        }

        void signatureBlock() throws IOException {
            if (y - PDF_SIGNATURE_BLOCK_HEIGHT < PDF_MARGIN) {
                newPage();
            }
            y -= 50;
            drawLine(PDF_MARGIN, PDF_MARGIN + 220);
            drawLine(PDF_MARGIN + 320, PDF_MARGIN + 540);
            y -= PDF_LINE_HEIGHT;
            drawAt(PDF_MARGIN, regular, PDF_FONT_SIZE, "Firma del docente");
            drawAt(PDF_MARGIN + 320, regular, PDF_FONT_SIZE, "Firma de Dirección");
        }

        private void drawLine(float fromX, float toX) throws IOException {
            content.moveTo(fromX, y);
            content.lineTo(toX, y);
            content.stroke();
        }

        private void drawAt(float x, PDFont font, float size, String value) throws IOException {
            drawAt(x, font, size, value, y);
        }

        private void drawAt(float x, PDFont font, float size, String value, float lineY) throws IOException {
            content.beginText();
            content.setFont(font, size);
            content.newLineAtOffset(x + PDF_CELL_PADDING, lineY);
            content.showText(encodable(value));
            content.endText();
        }

        private List<String> wrap(String value, float maxWidth) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            for (String word : encodable(value).split(" ")) {
                for (String piece : breakLongWord(word, maxWidth)) {
                    String candidate = current.length() == 0 ? piece : current + " " + piece;
                    if (width(candidate) <= maxWidth) {
                        current = new StringBuilder(candidate);
                    } else {
                        lines.add(current.toString());
                        current = new StringBuilder(piece);
                    }
                }
            }
            lines.add(current.toString());
            return lines;
        }

        private List<String> breakLongWord(String word, float maxWidth) throws IOException {
            List<String> pieces = new ArrayList<>();
            StringBuilder piece = new StringBuilder();
            for (char ch : word.toCharArray()) {
                if (piece.length() > 0 && width(piece.toString() + ch) > maxWidth) {
                    pieces.add(piece.toString());
                    piece = new StringBuilder();
                }
                piece.append(ch);
            }
            pieces.add(piece.toString());
            return pieces;
        }

        private float width(String value) throws IOException {
            return regular.getStringWidth(value) / 1000 * PDF_FONT_SIZE;
        }

        private static String encodable(String value) {
            StringBuilder out = new StringBuilder();
            for (char ch : (value == null ? "" : value).toCharArray()) {
                boolean printableAscii = ch >= 32 && ch <= 126;
                boolean latin1 = ch >= 160 && ch <= 255;
                out.append(printableAscii || latin1 ? ch : (Character.isWhitespace(ch) ? ' ' : '?'));
            }
            return out.toString();
        }
    }
}
