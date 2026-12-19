package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.exception.AttendanceAlreadyRecordedException;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentRaceFixtures;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AttendanceRecordingConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private SectionAttendanceRecorder recorder;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long enrollmentId;
    private Long firstInstructorId;
    private Long secondInstructorId;

    private void persistEnrollmentAndInstructors() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            ProgramEnrollmentRaceFixtures fixtures = new ProgramEnrollmentRaceFixtures(entityManager);
            var program = fixtures.cycle().program();
            var term = fixtures.term();
            var section = fixtures.section(fixtures.cycle().subject(), term, fixtures.cycleOf(program, term), 20);
            enrollmentId = fixtures.sectionEnrollment(fixtures.programEnrollment(program), section, EnrollmentStatus.IN_PROGRESS,
                    LocalDateTime.now()).getId();
            firstInstructorId = persistInstructor("A" + System.nanoTime());
            secondInstructorId = persistInstructor("B" + System.nanoTime());
        });
    }

    private Long persistInstructor(String dni) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Docente");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        Instructor instructor = new Instructor();
        instructor.setPerson(person);
        entityManager.persist(instructor);
        return instructor.getId();
    }

    private Callable<Object> record(Long instructorId, LocalDate classDate, AttendanceStatus status) {
        return () -> new TransactionTemplate(transactionManager).execute(tx ->
                recorder.recordProgramAttendance(enrollmentId, classDate, status, entityManager.getReference(Instructor.class, instructorId)));
    }

    @RepeatedTest(5)
    void twoInstructorsRecordingTheSameStudentAndDayNeverLeaveMoreThanOneAttendanceRow() throws Exception {
        persistEnrollmentAndInstructors();
        LocalDate classDate = LocalDate.now().minusDays(30);

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(
                record(firstInstructorId, classDate, AttendanceStatus.PRESENT),
                record(secondInstructorId, classDate, AttendanceStatus.ABSENT)));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(attendanceRows(classDate)).isEqualTo(1);
    }

    @Disabled("Defecto de concurrencia #2427: el hilo perdedor recibe DataIntegrityViolationException en lugar de AttendanceAlreadyRecordedException")
    @RepeatedTest(5)
    void loserOfTwoInstructorsRecordingDifferentStatusesGetsTheAlreadyRecordedError() throws Exception {
        persistEnrollmentAndInstructors();
        LocalDate classDate = LocalDate.now().minusDays(30);

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(
                record(firstInstructorId, classDate, AttendanceStatus.PRESENT),
                record(secondInstructorId, classDate, AttendanceStatus.ABSENT)));

        assertThat(outcomes).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).singleElement()
                .satisfies(outcome -> assertThat(outcome.failure()).isInstanceOf(AttendanceAlreadyRecordedException.class));
        assertThat(attendanceRows(classDate)).isEqualTo(1);
    }

    @Disabled("Defecto de concurrencia #2427: el hilo perdedor recibe DataIntegrityViolationException en lugar del resultado idempotente")
    @RepeatedTest(5)
    void twoInstructorsRecordingTheSameStatusBothSucceedWithTheSameRow() throws Exception {
        persistEnrollmentAndInstructors();
        LocalDate classDate = LocalDate.now().minusDays(30);

        List<Outcome<Object>> outcomes = ConcurrentRace.run(List.of(
                record(firstInstructorId, classDate, AttendanceStatus.PRESENT),
                record(secondInstructorId, classDate, AttendanceStatus.PRESENT)));

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(attendanceRows(classDate)).isEqualTo(1);
    }

    private Integer attendanceRows(LocalDate classDate) {
        return jdbcTemplate.queryForObject("select count(*) from attendance where program_section_enrollment_id = ? and class_date = ?",
                Integer.class, enrollmentId, classDate);
    }
}
