package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.entity.WithdrawalReason;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CohortRetentionReaderIT extends AbstractIntegrationTest {

    private static final int FIRST_CLOSED_YEAR = 2080;
    private static final int SECOND_CLOSED_YEAR = 2081;
    private static final int OPEN_YEAR = 2082;
    private static final LocalDateTime NOW = LocalDateTime.of(OPEN_YEAR, 4, 1, 0, 0);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CohortRetentionReader reader;

    private CycleTestFixtures fixtures;
    private Institution institution;
    private Program program;
    private SubjectSection firstClosedSection;
    private SubjectSection secondClosedSection;
    private SubjectSection openSection;

    @BeforeEach
    void seedThreeConsecutiveTerms() {
        fixtures = new CycleTestFixtures(entityManager);
        program = fixtures.program();
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        firstClosedSection = sectionIn(fixtures.term(FIRST_CLOSED_YEAR));
        secondClosedSection = sectionIn(fixtures.term(SECOND_CLOSED_YEAR));
        openSection = sectionIn(fixtures.term(OPEN_YEAR));
    }

    @Test
    void everyEnrollmentOfACohortFallsInExactlyOneOutcome() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        ProgramEnrollment graduated = enroll(cohort, ProgramEnrollmentStatus.COMPLETED, null);
        ProgramEnrollment abandoned = enroll(cohort, ProgramEnrollmentStatus.ENROLLED, WithdrawalReason.ABANDONO);
        attend(abandoned, secondClosedSection);
        ProgramEnrollment switchedProgram = enroll(cohort, ProgramEnrollmentStatus.WITHDRAWN, WithdrawalReason.CAMBIO_CARRERA);
        ProgramEnrollment stillStudying = enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);
        attend(stillStudying, secondClosedSection);
        assertThat(graduated).isNotNull();
        assertThat(switchedProgram).isNotNull();

        CohortRetentionRowView row = onlyRow(cohort);

        assertThat(row.enrolled()).isEqualTo(4);
        assertThat(row.graduated()).isEqualTo(1);
        assertThat(row.droppedOut()).isEqualTo(1);
        assertThat(row.otherWithdrawn()).isEqualTo(1);
        assertThat(row.active()).isEqualTo(1);
        assertThat(row.programId()).isEqualTo(program.getId());
    }

    @Test
    void anActiveEnrollmentWithoutCourseworkInTheLastTwoClosedTermsIsDroppedOut() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        ProgramEnrollment inactive = enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);
        attend(inactive, null);

        assertThat(onlyRow(cohort).droppedOut()).isEqualTo(1);
    }

    @Test
    void courseworkInEitherOfTheLastTwoClosedTermsKeepsTheEnrollmentActive() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        attend(enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null), firstClosedSection);
        attend(enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null), secondClosedSection);

        CohortRetentionRowView row = onlyRow(cohort);

        assertThat(row.active()).isEqualTo(2);
        assertThat(row.droppedOut()).isZero();
    }

    @Test
    void courseworkInAnOpenTermKeepsTheEnrollmentActive() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        attend(enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null), openSection);

        assertThat(onlyRow(cohort).active()).isEqualTo(1);
    }

    @Test
    void aCohortThatStartedAfterTheTwoClosedTermsBeganIsNotJudgedByInactivity() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(SECOND_CLOSED_YEAR, 8, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        CohortRetentionRowView row = onlyRow(cohort);

        assertThat(row.active()).isEqualTo(1);
        assertThat(row.droppedOut()).isZero();
    }

    @Test
    void withdrawnCourseworkDoesNotCountAsEnrollment() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        ProgramEnrollment dropped = enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);
        SubjectSectionEnrollment sectionEnrollment = attend(dropped, secondClosedSection);
        sectionEnrollment.setStatus(EnrollmentStatus.WITHDRAWN);

        assertThat(onlyRow(cohort).droppedOut()).isEqualTo(1);
    }

    @Test
    void withoutTwoClosedTermsNobodyIsDroppedOutByInactivity() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        List<CohortRetentionRowView> rows = reader.readCohortRetention(program.getId(), LocalDateTime.of(2000, 1, 1, 0, 0));

        assertThat(rows).singleElement().satisfies(row -> assertThat(row.droppedOut()).isZero());
    }

    @Test
    void averageTimeToGraduationIsTheMeanOfTheMonthsBetweenEnrollmentAndCompletion() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        graduateAfterMonths(cohort, 24);
        graduateAfterMonths(cohort, 30);
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        assertThat(onlyRow(cohort).averageMonthsToGraduation()).isCloseTo(27.0, org.assertj.core.data.Offset.offset(0.1));
    }

    @Test
    void timeToGraduationPercentilesSplitTheGraduatesByMonths() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        graduateAfterMonths(cohort, 24);
        graduateAfterMonths(cohort, 30);
        graduateAfterMonths(cohort, 42);

        CohortRetentionRowView row = onlyRow(cohort);

        assertThat(row.medianMonthsToGraduation()).isCloseTo(30.0, org.assertj.core.data.Offset.offset(0.3));
        assertThat(row.p25MonthsToGraduation()).isCloseTo(27.0, org.assertj.core.data.Offset.offset(0.3));
        assertThat(row.p75MonthsToGraduation()).isCloseTo(36.0, org.assertj.core.data.Offset.offset(0.3));
    }

    @Test
    void funnelCountsEnrollmentsThatStartedCourseworkAndGraduatesCountAsHavingReachedEveryStep() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);
        attend(enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null), openSection);
        graduateAfterMonths(cohort, 30);

        CohortRetentionRowView row = onlyRow(cohort);

        assertThat(row.enrolled()).isEqualTo(3);
        assertThat(row.startedCoursework()).isEqualTo(2);
        assertThat(row.reachedHalfway()).isEqualTo(1);
    }

    @Test
    void aCohortWithoutGraduatesHasNoGraduationTimePercentiles() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        CohortRetentionRowView row = onlyRow(cohort);

        assertThat(row.medianMonthsToGraduation()).isNull();
        assertThat(row.p25MonthsToGraduation()).isNull();
        assertThat(row.p75MonthsToGraduation()).isNull();
    }

    @Test
    void aCohortWithoutGraduatesHasNoAverageTimeToGraduation() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        assertThat(onlyRow(cohort).averageMonthsToGraduation()).isNull();
    }

    @Test
    void aCohortWithAStudentFromTheLegacyFileIncludesImportedData() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null).getStudent().getPerson().setLegacyFile("L-100");
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        assertThat(onlyRow(cohort).includesImportedData()).isTrue();
    }

    @Test
    void aCohortWithoutStudentsFromTheLegacyFileDoesNotIncludeImportedData() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        assertThat(onlyRow(cohort).includesImportedData()).isFalse();
    }

    @Test
    void programFilterKeepsOtherProgramsOut() {
        ProgramCohort cohort = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(cohort, ProgramEnrollmentStatus.ENROLLED, null);

        assertThat(reader.readCohortRetention(program.getId() + 100_000, NOW)).isEmpty();
    }

    @Test
    void cohortsComeNewestFirst() {
        ProgramCohort older = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 2, 3, 1));
        ProgramCohort newer = cohortStarting(LocalDate.of(FIRST_CLOSED_YEAR - 1, 3, 1));
        enroll(older, ProgramEnrollmentStatus.ENROLLED, null);
        enroll(newer, ProgramEnrollmentStatus.ENROLLED, null);

        assertThat(reader.readCohortRetention(program.getId(), NOW)).extracting(CohortRetentionRowView::cohortId)
                .containsExactly(newer.getId(), older.getId());
    }

    private CohortRetentionRowView onlyRow(ProgramCohort cohort) {
        entityManager.flush();
        return reader.readCohortRetention(program.getId(), NOW).stream()
                .filter(row -> row.cohortId() == cohort.getId())
                .findFirst()
                .orElseThrow();
    }

    private SubjectSection sectionIn(Term term) {
        AcademicOfferingCycle cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        return fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
    }

    private ProgramCohort cohortStarting(LocalDate cursadaStart) {
        Term term = fixtures.term(OPEN_YEAR + 10);
        ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
        template.setProgram(program);
        template.setTerm(term);
        TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
        template.setCreatedByPersonId(fixtures.person().getId());
        entityManager.persist(template);
        TestTemplateTerms.publish(entityManager, template);
        ProgramCohort cohort = new ProgramCohort();
        cohort.setTemplateId(template.getId());
        cohort.setProgramId(program.getId());
        cohort.setTermId(term.getId());
        cohort.setIntake(CohortIntake.FIRST);
        cohort.setAdmissionStart(cursadaStart.minusDays(60));
        cohort.setAdmissionEnd(cursadaStart.minusDays(1));
        cohort.setCursadaStart(cursadaStart);
        cohort.setCreatedBy(fixtures.person());
        entityManager.persist(cohort);
        entityManager.flush();
        return cohort;
    }

    private ProgramEnrollment enroll(ProgramCohort cohort, ProgramEnrollmentStatus status, WithdrawalReason reason) {
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        student.setWithdrawalReason(reason);
        entityManager.persist(student);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setProgramCohort(cohort);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        if (status == ProgramEnrollmentStatus.COMPLETED) {
            enrollment.setCompletionDate(LocalDateTime.now());
        }
        if (status == ProgramEnrollmentStatus.WITHDRAWN) {
            enrollment.setWithdrawalEffectiveDate(LocalDate.now());
        }
        entityManager.persist(enrollment);
        return enrollment;
    }

    private void graduateAfterMonths(ProgramCohort cohort, int months) {
        ProgramEnrollment enrollment = enroll(cohort, ProgramEnrollmentStatus.COMPLETED, null);
        enrollment.setEnrollmentDate(enrollment.getCompletionDate().minusMonths(months));
    }

    private SubjectSectionEnrollment attend(ProgramEnrollment programEnrollment, SubjectSection section) {
        if (section == null) {
            return null;
        }
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(programEnrollment.getStudent());
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        return enrollment;
    }
}
