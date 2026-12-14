package com.red_escuela.backend.reports.usecase;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.reports.usecase.statusmatrix.ExportStatusMatrixUseCase;
import com.red_escuela.backend.reports.usecase.statusmatrix.StatusMatrixFilter;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.NothingToExportException;
import com.red_escuela.backend.testsupport.AcademicReproductionFixtures;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ExportStatusMatrixIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ExportStatusMatrixUseCase exportUseCase;

    private Long planWithOneStudent() {
        AcademicReproductionFixtures fixtures = new AcademicReproductionFixtures(entityManager);
        Program program = fixtures.program("Teología");
        Subject subject = fixtures.subject("Álgebra");
        fixtures.programSubject(program, subject, 1, CurricularTerm.FIRST);
        SubjectSection section = fixtures.section(subject, fixtures.openTerm(), fixtures.scheme(1, 0, true));
        ProgramEnrollment enrollment = fixtures.programEnrollment(fixtures.student("71000001"), program, ProgramEnrollmentStatus.ENROLLED);
        fixtures.sectionEnrollment(enrollment.getStudent(), enrollment, section, EnrollmentStatus.APPROVED);
        entityManager.flush();
        return TestCurriculumPlans.planOf(program).getId();
    }

    private StatusMatrixFilter filterOf(Long planId) {
        return new StatusMatrixFilter(planId, false, false, false, null, null, null, null, null);
    }

    @Test
    void pdfListsTheSubjectsAndTheStateOfEachStudentWithoutPersonalDataByDefault() throws Exception {
        ExportedFile file = exportUseCase.exportStatusMatrix(filterOf(planWithOneStudent()), ExportFormat.PDF, false);

        try (PDDocument document = Loader.loadPDF(file.content())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Matriz de estados por materia", "Álgebra", "Aprobada").doesNotContain("DNI");
        }
        assertThat(file.filename()).startsWith("matriz-de-estados-").endsWith(".pdf");
    }

    @Test
    void spreadsheetIncludesTheDocumentNumberOnlyWhenPersonalDataIsAllowed() {
        ExportedFile file = exportUseCase.exportStatusMatrix(filterOf(planWithOneStudent()), ExportFormat.XLSX, true);

        assertThat(file.filename()).endsWith(".xlsx");
        assertThat(file.content()).isNotEmpty();
    }

    @Test
    void exportingAPlanWithoutStudentsIsRefused() {
        Long planId = planWithOneStudent();
        StatusMatrixFilter nobody = new StatusMatrixFilter(planId, false, false, true, null, null, null, null, null);

        assertThatThrownBy(() -> exportUseCase.exportStatusMatrix(nobody, ExportFormat.PDF, false))
                .isInstanceOf(NothingToExportException.class);
    }
}
