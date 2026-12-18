package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.red_escuela.backend.attendance.entity.AttendanceStatus.ABSENT;
import static com.red_escuela.backend.attendance.entity.AttendanceStatus.JUSTIFICATION_PENDING;
import static com.red_escuela.backend.attendance.entity.AttendanceStatus.JUSTIFIED;
import static com.red_escuela.backend.attendance.entity.AttendanceStatus.PRESENT;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AttendanceRiskReaderIT extends AbstractIntegrationTest {

    private static final LocalDate FIRST_CLASS = LocalDate.of(2025, 9, 1);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AttendanceRiskReader reader;

    private CycleTestFixtures fixtures;
    private Institution institution;
    private Term term;
    private Program program;
    private SubjectSection section;
    private Instructor recorder;

    @BeforeEach
    void seedSectionWithAQuarterAbsenceLimit() {
        fixtures = new CycleTestFixtures(entityManager);
        term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
        program = fixtures.program();
        var cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        recorder = fixtures.instructor();
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
    }

    @Test
    void riskIncludesStudentAboveEightyPercentOfLimitAndFlagsOnlyOverTheLimitAsFree() {
        SubjectSectionEnrollment overLimit = enrollWith(ABSENT, ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment onLimit = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        enrollWith(ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        AttendanceRiskPageView page = reader.readProgramEnrollmentRiskPage(scope(), 0, 10);

        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.rows()).extracting(AttendanceRiskRowView::enrollmentId)
                .containsExactly(overLimit.getId(), onLimit.getId());
        assertThat(page.rows()).extracting(AttendanceRiskRowView::risk)
                .containsExactly(StudentAttendanceRisk.FREE, StudentAttendanceRisk.NEAR_LIMIT);
    }

    @Test
    void riskThresholdIsInclusiveAtExactlyEightyPercentOfTheLimit() {
        SubjectSectionEnrollment exactlyAtThreshold = enrollWith(ABSENT, PRESENT, PRESENT, PRESENT, PRESENT);
        enrollWith(ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        AttendanceRiskPageView page = reader.readProgramEnrollmentRiskPage(scope(), 0, 10);

        assertThat(page.rows()).extracting(AttendanceRiskRowView::enrollmentId).containsExactly(exactlyAtThreshold.getId());
        assertThat(page.rows().get(0).risk()).isEqualTo(StudentAttendanceRisk.NEAR_LIMIT);
    }

    @Test
    void riskRowAgreesWithTheStandingOfTheSameEnrollment() {
        SubjectSectionEnrollment enrollment = enrollWith(ABSENT, JUSTIFICATION_PENDING, JUSTIFIED, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        AttendanceRiskRowView row = reader.readProgramEnrollmentRiskPage(scope(), 0, 10).rows().get(0);

        assertThat(row.enrollmentId()).isEqualTo(enrollment.getId());
        assertThat(row.standing().countableAbsences()).isEqualTo(2);
        assertThat(row.standing().classesHeld()).isEqualTo(8);
        assertThat(row.standing().absencePercent().points()).isEqualByComparingTo("25");
        assertThat(row.lastClassDate()).isEqualTo(FIRST_CLASS.plusDays(7));
        assertThat(row.subjectName()).isEqualTo(section.getSubject().getName());
        assertThat(row.programId()).isEqualTo(program.getId());
    }

    @Test
    void riskExcludesWithdrawnEnrollmentsAndInactiveProgramEnrollments() {
        SubjectSectionEnrollment withdrawn = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT);
        withdrawn.setStatus(EnrollmentStatus.WITHDRAWN);
        SubjectSectionEnrollment paused = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT);
        paused.getProgramEnrollment().setStatus(ProgramEnrollmentStatus.PAUSED);
        SubjectSectionEnrollment active = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT);

        AttendanceRiskPageView page = reader.readProgramEnrollmentRiskPage(scope(), 0, 10);

        assertThat(page.rows()).extracting(AttendanceRiskRowView::enrollmentId).containsExactly(active.getId());
        assertThat(reader.countProgramEnrollmentRisks(scope()).total()).isEqualTo(1);
    }

    @Test
    void riskIgnoresAbsencesOfCanceledClassSessions() {
        SubjectSectionEnrollment enrollment = enrollWith(ABSENT, PRESENT, PRESENT, PRESENT, PRESENT);
        ClassSession canceled = new ClassSession();
        canceled.setSubjectSection(section);
        canceled.setClassDate(FIRST_CLASS);
        canceled.setStatus(ClassSessionStatus.CANCELED);
        canceled.setCreatedBy(recorder);
        entityManager.persist(canceled);

        assertThat(reader.readProgramEnrollmentRiskPage(scope(), 0, 10).rows())
                .extracting(AttendanceRiskRowView::enrollmentId).doesNotContain(enrollment.getId());
    }

    @Test
    void riskExcludesEnrollmentsOfSectionsWithoutAbsenceLimit() {
        section.setMaxAbsenceRate(null);
        enrollWith(ABSENT, ABSENT, ABSENT, PRESENT);

        assertThat(reader.readProgramEnrollmentRiskPage(scope(), 0, 10).totalElements()).isZero();
        assertThat(reader.countProgramEnrollmentRisks(scope()).total()).isZero();
    }

    @Test
    void riskFiltersByProgramAndTermWithoutLeakingOtherScopes() {
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT);

        assertThat(reader.countProgramEnrollmentRisks(new AttendanceRiskScope(program.getId(), term.getId())).total()).isEqualTo(1);
        assertThat(reader.countProgramEnrollmentRisks(new AttendanceRiskScope(program.getId(), term.getId() + 100_000)).total()).isZero();
        assertThat(reader.countProgramEnrollmentRisks(new AttendanceRiskScope(program.getId() + 100_000, null)).total()).isZero();
    }

    @Test
    void riskPagesAreOrderedBySeverityAndReportTheTotal() {
        SubjectSectionEnrollment worst = enrollWith(ABSENT, ABSENT, ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment middle = enrollWith(ABSENT, ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment lightest = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        AttendanceRiskPageView first = reader.readProgramEnrollmentRiskPage(scope(), 0, 2);
        AttendanceRiskPageView second = reader.readProgramEnrollmentRiskPage(scope(), 1, 2);

        assertThat(first.totalElements()).isEqualTo(3);
        assertThat(first.rows()).extracting(AttendanceRiskRowView::enrollmentId).containsExactly(worst.getId(), middle.getId());
        assertThat(second.rows()).extracting(AttendanceRiskRowView::enrollmentId).containsExactly(lightest.getId());
        assertThat(reader.countProgramEnrollmentRisks(scope())).isEqualTo(new AttendanceRiskCountView(1, 2));
    }

    @Test
    void riskPageBeyondTheLastOneIsEmptyButKeepsTheTotal() {
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT);
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT);

        AttendanceRiskPageView beyond = reader.readProgramEnrollmentRiskPage(scope(), 5, 10);

        assertThat(beyond.rows()).isEmpty();
        assertThat(beyond.totalElements()).isEqualTo(2);
    }

    @Test
    void statusFilterSplitsFreeFromNearLimitAndTheBoundaryAtTheLimitIsNearLimit() {
        SubjectSectionEnrollment free = enrollWith(ABSENT, ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment atLimit = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        AttendanceRiskScope freeScope = new AttendanceRiskScope(program.getId(), term.getId(), AttendanceRiskStatus.FREE);
        AttendanceRiskScope nearScope = new AttendanceRiskScope(program.getId(), term.getId(), AttendanceRiskStatus.NEAR_LIMIT);

        AttendanceRiskPageView freePage = reader.readProgramEnrollmentRiskPage(freeScope, 0, 10);
        AttendanceRiskPageView nearPage = reader.readProgramEnrollmentRiskPage(nearScope, 0, 10);
        assertThat(freePage.rows()).extracting(AttendanceRiskRowView::enrollmentId).containsExactly(free.getId());
        assertThat(freePage.totalElements()).isEqualTo(1);
        assertThat(nearPage.rows()).extracting(AttendanceRiskRowView::enrollmentId).containsExactly(atLimit.getId());
        assertThat(nearPage.totalElements()).isEqualTo(1);
        assertThat(reader.countProgramEnrollmentRisks(freeScope)).isEqualTo(new AttendanceRiskCountView(0, 1));
        assertThat(reader.countProgramEnrollmentRisks(nearScope)).isEqualTo(new AttendanceRiskCountView(1, 0));
    }

    @Test
    void withoutStatusTheListAndCountKeepReturningBothBuckets() {
        enrollWith(ABSENT, ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        assertThat(reader.readProgramEnrollmentRiskPage(scope(), 0, 10).totalElements()).isEqualTo(2);
        assertThat(reader.countProgramEnrollmentRisks(scope())).isEqualTo(new AttendanceRiskCountView(1, 1));
    }

    @Test
    void equalAbsencePercentagesAreOrderedByEnrollmentId() {
        SubjectSectionEnrollment first = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment second = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment third = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        assertThat(reader.readProgramEnrollmentRiskPage(scope(), 0, 10).rows())
                .extracting(AttendanceRiskRowView::enrollmentId)
                .containsExactly(first.getId(), second.getId(), third.getId());
    }

    @Test
    void sortByAbsencesReversesTheDefaultOrderWhenAscending() {
        SubjectSectionEnrollment worst = enrollWith(ABSENT, ABSENT, ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT);
        SubjectSectionEnrollment lightest = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        assertThat(reader.readProgramEnrollmentRiskPage(scope(), null, AttendanceRiskSort.ABSENCES, false, 0, 10).rows())
                .extracting(AttendanceRiskRowView::enrollmentId).containsExactly(lightest.getId(), worst.getId());
        assertThat(reader.readProgramEnrollmentRiskPage(scope(), null, AttendanceRiskSort.ABSENCES, true, 0, 10).rows())
                .extracting(AttendanceRiskRowView::enrollmentId).containsExactly(worst.getId(), lightest.getId());
    }

    @Test
    void sortByStudentOrdersByLastNameAndFirstName() {
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);

        java.util.function.Function<AttendanceRiskRowView, String> key = row -> (row.lastName() + " " + row.firstName()).toLowerCase();
        java.util.List<String> ascending = reader.readProgramEnrollmentRiskPage(scope(), null, AttendanceRiskSort.STUDENT, false, 0, 10)
                .rows().stream().map(key).toList();
        java.util.List<String> descending = reader.readProgramEnrollmentRiskPage(scope(), null, AttendanceRiskSort.STUDENT, true, 0, 10)
                .rows().stream().map(key).toList();

        assertThat(ascending).hasSize(3).isSorted();
        assertThat(descending).containsExactlyElementsOf(ascending.reversed());
    }

    @Test
    void searchKeepsOnlyTheMatchingStudentAndTheTotalFollowsTheSearch() {
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        AttendanceRiskRowView target = reader.readProgramEnrollmentRiskPage(scope(), 0, 10).rows().get(0);

        AttendanceRiskPageView byLastName = reader.readProgramEnrollmentRiskPage(scope(), target.lastName().toUpperCase(), null, false, 0, 10);
        AttendanceRiskPageView byDocument = reader.readProgramEnrollmentRiskPage(scope(), target.documentNumber(), null, false, 0, 10);

        assertThat(byLastName.rows()).extracting(AttendanceRiskRowView::enrollmentId).contains(target.enrollmentId());
        assertThat(byLastName.totalElements()).isEqualTo(byLastName.rows().size());
        assertThat(byDocument.rows()).extracting(AttendanceRiskRowView::enrollmentId).contains(target.enrollmentId());
        assertThat(reader.readProgramEnrollmentRiskPage(scope(), "no-such-student-zzz", null, false, 0, 10).totalElements()).isZero();
    }

    @Test
    void searchMatchesTheSubjectAndTheSectionName() {
        SubjectSectionEnrollment enrollment = enrollWith(ABSENT, ABSENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT, PRESENT);
        AttendanceRiskRowView row = reader.readProgramEnrollmentRiskPage(scope(), 0, 10).rows().get(0);

        assertThat(reader.readProgramEnrollmentRiskPage(scope(), row.subjectName(), null, false, 0, 10).rows())
                .extracting(AttendanceRiskRowView::enrollmentId).containsExactly(enrollment.getId());
        assertThat(reader.readProgramEnrollmentRiskPage(scope(), row.sectionName(), null, false, 0, 10).rows())
                .extracting(AttendanceRiskRowView::enrollmentId).containsExactly(enrollment.getId());
    }

    private AttendanceRiskScope scope() {
        return new AttendanceRiskScope(program.getId(), term.getId());
    }

    private SubjectSectionEnrollment enrollWith(AttendanceStatus... statuses) {
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(program);
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        for (int index = 0; index < statuses.length; index++) {
            Attendance attendance = new Attendance();
            attendance.setProgramSubjectSectionEnrollment(enrollment);
            attendance.setClassDate(FIRST_CLASS.plusDays(index));
            attendance.setStatus(statuses[index]);
            attendance.setRecordedBy(recorder);
            entityManager.persist(attendance);
        }
        return enrollment;
    }
}
