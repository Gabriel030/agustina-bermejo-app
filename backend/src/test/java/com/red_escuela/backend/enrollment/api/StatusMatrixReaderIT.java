package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.persistence.QueryCountAssertions;
import com.red_escuela.backend.testsupport.AcademicReproductionFixtures;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StatusMatrixReaderIT extends AbstractIntegrationTest {

    private static final int SUBJECT_COUNT = 6;

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;
    @Autowired
    private StatusMatrixReader reader;

    private AcademicReproductionFixtures fixtures;
    private Program program;
    private Long planId;
    private Term term;
    private EvaluationScheme scheme;
    private final List<SubjectSection> sections = new ArrayList<>();
    private final List<Subject> subjects = new ArrayList<>();
    private int studentSequence = 70000000;

    @BeforeEach
    void plan() {
        fixtures = new AcademicReproductionFixtures(entityManager);
        program = fixtures.program("Teología");
        term = fixtures.openTerm();
        scheme = fixtures.scheme(1, 0, true);
        for (int index = 1; index <= SUBJECT_COUNT; index++) {
            Subject subject = fixtures.subject("Materia " + index);
            subjects.add(subject);
            fixtures.programSubject(program, subject, 1 + index / 4, CurricularTerm.FIRST);
            sections.add(fixtures.section(subject, term, scheme));
        }
        entityManager.flush();
        planId = TestCurriculumPlans.planOf(program).getId();
    }

    private ProgramEnrollment newStudent() {
        Student student = fixtures.student(String.valueOf(studentSequence++));
        return fixtures.programEnrollment(student, program, ProgramEnrollmentStatus.ENROLLED);
    }

    private void take(ProgramEnrollment enrollment, int subjectIndex, EnrollmentStatus status) {
        fixtures.sectionEnrollment(enrollment.getStudent(), enrollment, sections.get(subjectIndex), status);
    }

    private StatusMatrixQuery everyone() {
        return new StatusMatrixQuery(planId, false, false, false, null, null, null, null, null, null);
    }

    private StatusMatrixRowView rowOf(StatusMatrixView view, ProgramEnrollment enrollment) {
        return view.rows().stream().filter(row -> row.enrollmentId().equals(enrollment.getId())).findFirst().orElseThrow();
    }

    @Test
    void eachCellShowsTheStateOfTheLatestAttempt() {
        ProgramEnrollment mixed = newStudent();
        take(mixed, 0, EnrollmentStatus.APPROVED);
        take(mixed, 1, EnrollmentStatus.REGULAR);
        take(mixed, 2, EnrollmentStatus.FAILED);
        take(mixed, 3, EnrollmentStatus.IN_PROGRESS);
        take(mixed, 4, EnrollmentStatus.APPROVAL_PENDING);
        take(mixed, 5, EnrollmentStatus.WITHDRAWN);
        entityManager.flush();

        StatusMatrixRowView row = rowOf(reader.read(everyone()), mixed);

        assertThat(row.cells()).containsExactly(MatrixCellState.APPROVED, MatrixCellState.REQUIRES_FINAL,
                MatrixCellState.RETAKE, MatrixCellState.IN_PROGRESS, MatrixCellState.APPROVAL_PENDING,
                MatrixCellState.NOT_TAKEN);
        assertThat(row.approvedCount()).isEqualTo(1);
    }

    @Test
    void aRetakeAfterAFailureShowsInProgress() {
        ProgramEnrollment student = newStudent();
        take(student, 0, EnrollmentStatus.FAILED);
        entityManager.flush();
        SubjectSection secondChance = fixtures.section(subjects.get(0), term, scheme);
        fixtures.sectionEnrollment(student.getStudent(), student, secondChance, EnrollmentStatus.IN_PROGRESS);
        entityManager.flush();

        assertThat(rowOf(reader.read(everyone()), student).cells().get(0)).isEqualTo(MatrixCellState.IN_PROGRESS);
    }

    @Test
    void filtersNarrowTheRowsByPendingFinalsRetakesAndCell() {
        ProgramEnrollment finalPending = newStudent();
        take(finalPending, 0, EnrollmentStatus.REGULAR);
        ProgramEnrollment retaker = newStudent();
        take(retaker, 1, EnrollmentStatus.FAILED);
        ProgramEnrollment graduate = newStudent();
        for (int index = 0; index < SUBJECT_COUNT; index++) {
            take(graduate, index, EnrollmentStatus.APPROVED);
        }
        entityManager.flush();
        Long firstSubjectId = reader.read(everyone()).subjects().get(0).subjectId();

        StatusMatrixQuery pendingFinals = new StatusMatrixQuery(planId, false, true, false, null, null, null, null, null, null);
        StatusMatrixQuery retakes = new StatusMatrixQuery(planId, false, false, true, null, null, null, null, null, null);
        StatusMatrixQuery remaining = new StatusMatrixQuery(planId, true, false, false, null, null, null, null, null, null);
        StatusMatrixQuery cell = new StatusMatrixQuery(planId, false, false, false, firstSubjectId,
                MatrixCellState.REQUIRES_FINAL, null, null, null, null);

        assertThat(reader.read(pendingFinals).rows()).extracting(StatusMatrixRowView::enrollmentId)
                .containsExactly(finalPending.getId());
        assertThat(reader.read(retakes).rows()).extracting(StatusMatrixRowView::enrollmentId)
                .containsExactly(retaker.getId());
        assertThat(reader.read(remaining).rows()).extracting(StatusMatrixRowView::enrollmentId)
                .containsExactlyInAnyOrder(finalPending.getId(), retaker.getId())
                .doesNotContain(graduate.getId());
        assertThat(reader.read(cell).rows()).extracting(StatusMatrixRowView::enrollmentId)
                .containsExactly(finalPending.getId());
    }

    @Test
    void progressOrderPutsTheMostAdvancedStudentsFirst() {
        ProgramEnrollment behind = newStudent();
        take(behind, 0, EnrollmentStatus.APPROVED);
        ProgramEnrollment ahead = newStudent();
        take(ahead, 0, EnrollmentStatus.APPROVED);
        take(ahead, 1, EnrollmentStatus.APPROVED);
        entityManager.flush();

        StatusMatrixQuery byProgress = new StatusMatrixQuery(planId, false, false, false, null, null, null, null, null,
                StatusMatrixSort.PROGRESS);

        assertThat(reader.read(byProgress).rows()).extracting(StatusMatrixRowView::enrollmentId)
                .containsExactly(ahead.getId(), behind.getId());
    }

    @Test
    void theNumberOfQueriesDoesNotGrowWithTheNumberOfStudents() {
        for (int index = 0; index < 5; index++) {
            ProgramEnrollment student = newStudent();
            take(student, index % SUBJECT_COUNT, EnrollmentStatus.APPROVED);
        }
        entityManager.flush();
        entityManager.clear();
        QueryCountAssertions.assertAtMostQueries(entityManagerFactory, 8, () -> reader.read(everyone()));

        for (int index = 0; index < 120; index++) {
            ProgramEnrollment student = newStudent();
            for (int subject = 0; subject < SUBJECT_COUNT; subject++) {
                take(student, subject, index % 2 == 0 ? EnrollmentStatus.APPROVED : EnrollmentStatus.REGULAR);
            }
        }
        entityManager.flush();
        entityManager.clear();

        StatusMatrixView view = QueryCountAssertions.assertAtMostQueries(entityManagerFactory, 8, () -> reader.read(everyone()));
        assertThat(view.rows()).hasSize(125);
    }
}
