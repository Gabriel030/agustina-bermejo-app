package com.red_escuela.backend.graduation.certificate.report.render;

import com.red_escuela.backend.graduation.api.ReportDocument;
import com.red_escuela.backend.graduation.api.ReportSignatoryView;
import com.red_escuela.backend.graduation.certificate.engine.CertificateAssets;
import com.red_escuela.backend.graduation.certificate.engine.CertificateTexts;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReportPdfRendererTest {

    private final ReportPdfRenderer renderer = new ReportPdfRenderer();

    private final CertificateAssets assets = new CertificateAssets(null, List.of(), null,
            new CertificateTexts("Instituto de Prueba", null, null, null, null, null, "Reporte emitido digitalmente."));

    private ReportDocument document(int rows, List<ReportSignatoryView> signers) {
        List<List<String>> data = new ArrayList<>();
        for (int index = 0; index < rows; index++) {
            data.add(List.of("Apellido " + index, "Nombre " + index, "Aprobada"));
        }
        return new ReportDocument("Matriz de estados por materia", "carrera=Teología", "13/12/2026 09:41", "Respaldo",
                List.of("Apellido", "Nombre", "Estado"), data, signers);
    }

    private List<String> pagesOf(byte[] pdf) throws Exception {
        List<String> pages = new ArrayList<>();
        try (PDDocument loaded = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= loaded.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(loaded));
            }
        }
        return pages;
    }

    @Test
    void firstPageShowsTemplateInstituteTitleFiltersAndIssueTime() throws Exception {
        List<String> pages = pagesOf(renderer.render(document(3, List.of()), assets));

        assertThat(pages.get(0)).contains("Instituto de Prueba", "Matriz de estados por materia", "Filtros: carrera=Teología",
                "Emitido: 13/12/2026 09:41", "Reporte emitido digitalmente.", "Página 1 de 1");
    }

    @Test
    void fallsBackToTheInstitutionNameWhenTheTemplateHasNone() throws Exception {
        List<String> pages = pagesOf(renderer.render(document(2, List.of()), CertificateAssets.NONE));

        assertThat(pages.get(0)).contains("Respaldo");
    }

    @Test
    void longReportsPaginateWithContinuationHeaderAndSignOnlyOnTheLastPage() throws Exception {
        List<ReportSignatoryView> signers = List.of(new ReportSignatoryView(1L, "María Quiroga", "Representante legal", null),
                new ReportSignatoryView(2L, "Pablo Ledesma", "Director", null));

        List<String> pages = pagesOf(renderer.render(document(120, signers), assets));

        assertThat(pages.size()).isGreaterThan(2);
        assertThat(pages.get(1)).contains("(continuación)", "Página 2 de " + pages.size());
        assertThat(pages.get(0)).doesNotContain("María Quiroga");
        assertThat(pages.get(pages.size() - 1)).contains("María Quiroga", "Representante legal", "Pablo Ledesma", "Director");
    }
}
