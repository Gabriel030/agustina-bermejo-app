package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentOutcomeRecorder;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.domain.ClosureStudentAssessment;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.CommissionClosureStudent;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClosureFreeByAbsencesIT extends AbstractIntegrationTest {

    private static final LocalDate FIRST_CLASS = LocalDate.of(2025, 9, 1);

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ClosureRequirementsCalculator calculator;

    @Autowired
    private ClosureOutcomeApplier outcomeApplier;

    private CycleTestFixtures fixtures;
    private SubjectSection section;
    private Instructor recorder;
    private Program program;
    private Institution institution;
    private SubjectSectionEnrollment overTheLimit;
    private SubjectSectionEnrollment onTheLimit;

    @BeforeEach
    void seedSection() {
        fixtures = new CycleTestFixtures(entityManager);
        Term term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
        var cycle = fixtures.programCycle(fixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
        section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        recorder = fixtures.instructor();
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        program = fixtures.program();
        onTheLimit = enrollment();
        overTheLimit = enrollment();
        record(onTheLimit, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT,
                AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT,
                AttendanceStatus.ABSENT, AttendanceStatus.ABSENT);
        record(overTheLimit, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT,
                AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.ABSENT,
                AttendanceStatus.ABSENT, AttendanceStatus.ABSENT);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void studentOverTheAbsenceLimitIsFreeAtClosureAndLeavesTheOpenStatus() {
        List<ClosureStudentAssessment> assessments = calculator.calculate(SectionKind.PROGRAM, section.getId());

        assertThat(assessments).filteredOn(assessment -> assessment.enrollmentId().equals(overTheLimit.getId()))
                .singleElement()
                .satisfies(assessment -> assertThat(assessment.finalCondition()).contains(ClosureFinalCondition.FREE));
        assertThat(assessments).filteredOn(assessment -> assessment.enrollmentId().equals(onTheLimit.getId()))
                .singleElement()
                .satisfies(assessment -> assertThat(assessment.finalCondition().orElse(null)).isNotEqualTo(ClosureFinalCondition.FREE));

        outcomeApplier.applyClosedResults(SectionKind.PROGRAM, List.of(CommissionClosureStudent.builder()
                .enrollmentId(overTheLimit.getId()).finalCondition(ClosureFinalCondition.FREE).build()));
        entityManager.flush();
        entityManager.clear();

        SubjectSectionEnrollment closed = entityManager.find(SubjectSectionEnrollment.class, overTheLimit.getId());
        assertThat(closed.getStatus()).isEqualTo(EnrollmentStatus.FAILED);
        assertThat(closed.getWithdrawalReason()).isEqualTo(SectionEnrollmentOutcomeRecorder.FREE_OUTCOME_REASON);
    }

    private SubjectSectionEnrollment enrollment() {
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
        return enrollment;
    }

    private void record(SubjectSectionEnrollment enrollment, AttendanceStatus... statuses) {
        for (int index = 0; index < statuses.length; index++) {
            Attendance attendance = new Attendance();
            attendance.setProgramSubjectSectionEnrollment(enrollment);
            attendance.setClassDate(FIRST_CLASS.plusDays(index));
            attendance.setStatus(statuses[index]);
            attendance.setRecordedBy(recorder);
            entityManager.persist(attendance);
        }
    }
}
