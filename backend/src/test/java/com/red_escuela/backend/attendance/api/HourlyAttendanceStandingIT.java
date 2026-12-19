package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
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
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class HourlyAttendanceStandingIT extends AbstractIntegrationTest {

    private static final LocalDate FIRST_CLASS = LocalDate.of(2025, 9, 1);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AttendanceStandingReader reader;

    private CycleTestFixtures fixtures;
    private Program cycleProgram;
    private SubjectSection section;
    private Instructor recorder;
    private Student student;
    private SubjectSectionEnrollment enrollment;

    @BeforeEach
    void seedSectionWithThreeClasses() {
        fixtures = new CycleTestFixtures(entityManager);
        var term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
        cycleProgram = fixtures.program();
        var cycle = fixtures.programCycle(cycleProgram, term, AcademicOfferingCycleStatus.APPROVED);
        section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
        recorder = fixtures.instructor();
        session(0, LocalTime.of(8, 0), LocalTime.of(10, 0));
        session(1, LocalTime.of(10, 0), LocalTime.of(11, 0));
        session(2, null, null);
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        enrollment = enrollment();
        record(AttendanceStatus.ABSENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT);
        entityManager.flush();
    }

    @Test
    void perClassRegimeKeepsCountingEveryClassAsOne() {
        AttendanceStanding standing = reader.readProgramEnrollmentStanding(enrollment.getId());

        assertThat(standing.absencePercent().points()).isEqualByComparingTo("33.33");
        assertThat(standing.heldHours()).isNull();
        assertThat(standing.classesWithoutSchedule()).isZero();
        assertThat(standing.allowedAbsences()).isEqualTo(0);
    }

    @Test
    void perHourRegimeWeighsAMissedTwoHourClassTwiceAsMuchAsAOneHourClass() {
        cycleProgram.changeAttendanceRegime(AttendanceRegime.PER_HOUR, 60);
        entityManager.flush();

        AttendanceStanding standing = reader.readProgramEnrollmentStanding(enrollment.getId());

        assertThat(standing.heldHours()).isEqualByComparingTo("4.00");
        assertThat(standing.absentHours()).isEqualByComparingTo("2.00");
        assertThat(standing.absencePercent().points()).isEqualByComparingTo("50");
        assertThat(standing.exceedsAbsenceLimit()).isTrue();
        assertThat(standing.allowedAbsences()).isEqualTo(1);
        assertThat(standing.remainingAbsences()).isZero();
        assertThat(standing.classesHeld()).isEqualTo(3);
        assertThat(standing.countableAbsences()).isEqualTo(1);
    }

    @Test
    void aClassWithoutScheduleWeighsOneAndIsFlagged() {
        cycleProgram.changeAttendanceRegime(AttendanceRegime.PER_HOUR, 60);
        entityManager.flush();

        assertThat(reader.readProgramEnrollmentStanding(enrollment.getId()).classesWithoutSchedule()).isEqualTo(1);
    }

    @Test
    void theClassHourDurationChangesTheWeights() {
        cycleProgram.changeAttendanceRegime(AttendanceRegime.PER_HOUR, 45);
        entityManager.flush();

        AttendanceStanding standing = reader.readProgramEnrollmentStanding(enrollment.getId());

        assertThat(standing.absentHours()).isEqualByComparingTo("2.67");
        assertThat(standing.heldHours()).isEqualByComparingTo("5.00");
    }

    @Test
    void batchSectionAndSingleReadsAgreeUnderPerHour() {
        cycleProgram.changeAttendanceRegime(AttendanceRegime.PER_HOUR, 60);
        entityManager.flush();

        AttendanceStanding single = reader.readProgramEnrollmentStanding(enrollment.getId());

        assertThat(reader.readProgramEnrollmentStandings(List.of(enrollment.getId())).get(enrollment.getId())).isEqualTo(single);
        assertThat(reader.readProgramSectionStandings(section.getId(), section.getMaxAbsenceRate()).get(enrollment.getId()))
                .isEqualTo(single);
        Map<Long, AttendanceStanding> counts = reader.readProgramEnrollmentCounts(List.of(enrollment.getId()));
        assertThat(counts.get(enrollment.getId()).absencePercent()).isEqualTo(single.absencePercent());
    }

    private void session(int offsetDays, LocalTime start, LocalTime end) {
        ClassSession session = new ClassSession();
        session.setSubjectSection(section);
        session.setClassDate(FIRST_CLASS.plusDays(offsetDays));
        session.setStatus(ClassSessionStatus.HELD);
        session.setStartTime(start);
        session.setEndTime(end);
        session.setCreatedBy(recorder);
        entityManager.persist(session);
    }

    private SubjectSectionEnrollment enrollment() {
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(fixtures.program());
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        SubjectSectionEnrollment sectionEnrollment = new SubjectSectionEnrollment();
        sectionEnrollment.setStudent(student);
        sectionEnrollment.setProgramEnrollment(programEnrollment);
        sectionEnrollment.setSubjectSection(section);
        sectionEnrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        sectionEnrollment.setEnrolledAt(LocalDateTime.now());
        sectionEnrollment.setAttemptNumber(1);
        entityManager.persist(sectionEnrollment);
        return sectionEnrollment;
    }

    private void record(AttendanceStatus... statuses) {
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
