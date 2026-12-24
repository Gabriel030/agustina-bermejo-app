package com.red_escuela.backend.graduation.certificate.intermediatetitle.render;

import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.engine.QrMatrixFactory;
import com.red_escuela.backend.graduation.certificate.engine.SignatorySnapshot;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptCondition;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptLine;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptSnapshot;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateVerificationUrl;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PartialTranscriptPdfRendererTest {

    private final PartialTranscriptPdfRenderer renderer = new PartialTranscriptPdfRenderer(new QrMatrixFactory(),
            new CertificateVerificationUrl("https://app.example/"));
    private final CertificateCode code = new CertificateCode("7QK3M9XH2VBN4T8R5W6YZ0A1B2");

    private PartialTranscriptSnapshot snapshot(List<PartialTranscriptLine> subjects, String resolution) {
        return new PartialTranscriptSnapshot("PÉREZ, ANA", "DNI", "30123456", "Tecnicatura en Enfermería", "Instituto de prueba", 7L,
                "Auxiliar de Enfermería", resolution, subjects, LocalDate.of(2026, 11, 5),
                List.of(new SignatorySnapshot("Dirección", "Dirección académica")), "PARTIAL_TRANSCRIPT_BUILT_IN_V1");
    }

    private PartialTranscriptLine line(String name, String grade, LocalDate on, PartialTranscriptCondition condition) {
        return new PartialTranscriptLine(name, 1, new BigDecimal(grade), on, condition);
    }

    private String text(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private int pages(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return document.getNumberOfPages();
        }
    }

    @Test
    void listsEachSubjectWithGradeDateAndConditionAndTheNotOfficialTitleLegend() throws IOException {
        List<PartialTranscriptLine> subjects = List.of(
                line("Anatomía", "8.50", LocalDate.of(2026, 4, 1), PartialTranscriptCondition.APPROVED),
                line("Fisiología", "7.00", LocalDate.of(2026, 5, 20), PartialTranscriptCondition.BY_EQUIVALENCE));

        String text = text(renderer.render(snapshot(subjects, null), code));

        assertThat(text).contains("ANALÍTICO PARCIAL").contains("Condición")
                .contains("Anatomía").contains("8,50").contains("01/04/2026").contains("Aprobada")
                .contains("Fisiología").contains("7,00").contains("20/05/2026").contains("Por equivalencia")
                .contains("Este documento no reemplaza el título oficial");
    }

    @Test
    void printsTheOfficialResolutionAtTheFootOnlyWhenTheTitleHasOne() throws IOException {
        List<PartialTranscriptLine> subjects = List.of(line("Anatomía", "8.00", LocalDate.of(2026, 4, 1), PartialTranscriptCondition.APPROVED));

        assertThat(text(renderer.render(snapshot(subjects, "Res. 1234/26"), code))).contains("Resolución oficial del título: Res. 1234/26");
        assertThat(text(renderer.render(snapshot(subjects, null), code))).doesNotContain("Resolución oficial");
    }

    @Test
    void aLongListContinuesOnFurtherPagesAndKeepsEverySubject() throws IOException {
        List<PartialTranscriptLine> subjects = new ArrayList<>();
        for (int i = 1; i <= 70; i++) {
            subjects.add(line("Materia número " + i, "8.00", LocalDate.of(2026, 7, 1), PartialTranscriptCondition.APPROVED));
        }

        byte[] pdf = renderer.render(snapshot(subjects, "Res. 1234/26"), code);

        assertThat(pages(pdf)).isGreaterThan(1);
        assertThat(text(pdf)).contains("Materia número 1").contains("Materia número 70").contains("Analítico parcial (continuación)");
    }

    @Test
    void theSameSnapshotAndCodeAlwaysRenderTheSameBytes() {
        List<PartialTranscriptLine> subjects = List.of(line("Anatomía", "8.00", LocalDate.of(2026, 4, 1), PartialTranscriptCondition.APPROVED));

        assertThat(renderer.render(snapshot(subjects, null), code)).isEqualTo(renderer.render(snapshot(subjects, null), code));
    }
}
