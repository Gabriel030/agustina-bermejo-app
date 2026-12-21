package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.dto.RecordTeacherAttendanceRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TeacherAttendanceHttpTest extends CourseworkCharacterizationSupport {

    private static final LocalDate DAY_ONE = LocalDate.of(2026, 3, 2);
    private static final LocalDate DAY_TWO = LocalDate.of(2026, 3, 9);
    private static final LocalDate DAY_THREE = LocalDate.of(2026, 3, 16);
    private static final LocalDate DAY_FOUR = LocalDate.of(2026, 3, 23);
    private static final LocalDate DAY_FIVE = LocalDate.of(2026, 3, 30);

    private Classroom classroom(String key, String dniBase) {
        return persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
    }

    private long sessionOf(Classroom classroom, LocalDate day, String startTime, String endTime) throws Exception {
        postJson(classroom.teacher(), "/program-sections/" + classroom.section().getId() + "/attendance",
                new CargarAsistenciaRequest(day,
                        List.of(new AttendanceEntry(classroom.enrollment().getId(), AttendanceStatus.PRESENT)), "Tema", null))
                .andExpect(status().isCreated());
        entityManager.flush();
        Long id = jdbcTemplate.queryForObject(
                "select id from class_session where program_section_id = ? and class_date = ?",
                Long.class, classroom.section().getId(), day);
        if (startTime != null) {
            ClassSession session = entityManager.find(ClassSession.class, id);
            session.setStartTime(LocalTime.parse(startTime));
            session.setEndTime(LocalTime.parse(endTime));
            entityManager.flush();
        }
        return id;
    }

    private void cancel(long sessionId) {
        entityManager.find(ClassSession.class, sessionId).setStatus(ClassSessionStatus.CANCELED);
        entityManager.flush();
    }

    private String recordPath(long sessionId, Instructor instructor) {
        return "/class-sessions/" + sessionId + "/teacher-attendance/" + instructor.getId();
    }

    private ResultActions record(Person actor, long sessionId, Instructor instructor, TeacherAttendanceStatus status,
                                 LocalTime arrival, String reason) throws Exception {
        return putJson(actor, recordPath(sessionId, instructor), new RecordTeacherAttendanceRequest(status, arrival, reason));
    }

    private ResultActions getWithAuth(Person actor, String path) throws Exception {
        return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(actor)));
    }

    private Instructor addSecondTeacher(Classroom classroom, String key, String dni) {
        Person person = persistPerson(key, dni, "DOCENTE");
        Instructor instructor = persistInstructor(person);
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(classroom.section());
        assignment.setInstructor(instructor);
        assignment.setRole(InstructorRole.ASSISTANT);
        entityManager.persist(assignment);
        entityManager.flush();
        return instructor;
    }

    @Test
    void preceptorAndSubdirectorRecordTeacherAttendanceAndAgainUpdatesWithoutDuplicating() throws Exception {
        Classroom classroom = classroom("ta1", "7800001");
        Person preceptor = persistPerson("ta1.preceptor", "78000017", "PRECEPTOR");
        Person subdirector = persistPerson("ta1.sub", "78000018", "SUBDIRECTOR");
        long session = sessionOf(classroom, DAY_ONE, "10:00", "12:00");

        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.ABSENT, null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ABSENT"))
                .andExpect(jsonPath("$.instructorId").value(classroom.instructor().getId()));
        record(subdirector, session, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRESENT"));

        assertThat(countRows("TeacherAttendance", "e.classSession.id = " + session)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select recorded_by_id from teacher_attendance where class_session_id = ?",
                Long.class, session)).isEqualTo(subdirector.getId());
    }

    @Test
    void lateKeepsArrivalTimeAndOtherStatusesClearIt() throws Exception {
        Classroom classroom = classroom("ta2", "7800002");
        Person preceptor = persistPerson("ta2.preceptor", "78000027", "PRECEPTOR");
        long session = sessionOf(classroom, DAY_ONE, null, null);

        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.LATE, LocalTime.of(10, 15), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrivalTime").value("10:15:00"));
        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.PRESENT, LocalTime.of(10, 15), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrivalTime").doesNotExist());
    }

    @Test
    void justificationNeedsAReasonWithinTheLimitAndOtherStatusesDropIt() throws Exception {
        Classroom classroom = classroom("ta3", "7800003");
        Person preceptor = persistPerson("ta3.preceptor", "78000037", "PRECEPTOR");
        long session = sessionOf(classroom, DAY_ONE, null, null);

        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.JUSTIFIED, null, "   ")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TEACHER_JUSTIFICATION_REASON_REQUIRED"));
        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.JUSTIFIED, null, "x".repeat(501))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TEACHER_JUSTIFICATION_REASON_TOO_LONG"));
        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.JUSTIFIED, null, "Examen médico")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.justificationReason").value("Examen médico"));
        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.ABSENT, null, "ignorado")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.justificationReason").doesNotExist());
    }

    @Test
    void teachersStudentsAndAdministrativesCannotRecordAndInvalidTargetsAreRejected() throws Exception {
        Classroom classroom = classroom("ta4", "7800004");
        Classroom other = classroom("ta4b", "7800005");
        Person preceptor = persistPerson("ta4.preceptor", "78000047", "PRECEPTOR");
        Person administrative = persistPerson("ta4.admin", "78000048", "ADMINISTRATIVO");
        long session = sessionOf(classroom, DAY_ONE, null, null);
        long canceled = sessionOf(classroom, DAY_TWO, null, null);
        cancel(canceled);

        record(classroom.teacher(), session, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isForbidden());
        record(administrative, session, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isForbidden());
        record(classroom.student(), session, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isForbidden());
        record(preceptor, session, other.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isNotFound());
        record(preceptor, session + 1_000_000, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isNotFound());
        record(preceptor, canceled, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CANCELED"));

        assertThat(countRows("TeacherAttendance", "e.classSession.id in (" + session + "," + canceled + ")")).isZero();
    }

    @Test
    void twoTeachersOfTheSameClassHaveTheirOwnStatusAndEachSeesOnlyTheirOwn() throws Exception {
        Classroom classroom = classroom("ta5", "7800006");
        Instructor second = addSecondTeacher(classroom, "ta5.second", "7800007");
        Person secondPerson = second.getPerson();
        Person outsider = classroom("ta5b", "7800008").teacher();
        Person preceptor = persistPerson("ta5.preceptor", "78000067", "PRECEPTOR");
        Person director = persistPerson("ta5.director", "78000068", "DIRECTOR");
        long session = sessionOf(classroom, DAY_ONE, null, null);
        record(preceptor, session, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null).andExpect(status().isOk());
        record(preceptor, session, second, TeacherAttendanceStatus.ABSENT, null, null).andExpect(status().isOk());

        getWithAuth(preceptor, "/class-sessions/" + session + "/teacher-attendance")
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        getWithAuth(director, "/class-sessions/" + session + "/teacher-attendance")
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        getWithAuth(secondPerson, "/class-sessions/" + session + "/teacher-attendance")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("ABSENT"));
        getWithAuth(classroom.teacher(), "/class-sessions/" + session + "/teacher-attendance")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PRESENT"));
        getWithAuth(outsider, "/class-sessions/" + session + "/teacher-attendance").andExpect(status().isNotFound());
        getWithAuth(classroom.student(), "/class-sessions/" + session + "/teacher-attendance").andExpect(status().isForbidden());
    }

    @Test
    void periodReportMatchesTheHandCalculationAndSkipsCanceledClasses() throws Exception {
        Classroom classroom = classroom("ta6", "7800009");
        Person preceptor = persistPerson("ta6.preceptor", "78000097", "PRECEPTOR");
        long present = sessionOf(classroom, DAY_ONE, "10:00", "12:00");
        long late = sessionOf(classroom, DAY_TWO, "10:00", "11:00");
        long absent = sessionOf(classroom, DAY_THREE, "10:00", "11:00");
        long justified = sessionOf(classroom, DAY_FOUR, "10:00", "11:00");
        long canceledAfterwards = sessionOf(classroom, DAY_FIVE, "10:00", "11:00");
        record(preceptor, present, classroom.instructor(), TeacherAttendanceStatus.PRESENT, null, null).andExpect(status().isOk());
        record(preceptor, late, classroom.instructor(), TeacherAttendanceStatus.LATE, LocalTime.of(10, 10), null).andExpect(status().isOk());
        record(preceptor, absent, classroom.instructor(), TeacherAttendanceStatus.ABSENT, null, null).andExpect(status().isOk());
        record(preceptor, justified, classroom.instructor(), TeacherAttendanceStatus.JUSTIFIED, null, "Duelo").andExpect(status().isOk());
        record(preceptor, canceledAfterwards, classroom.instructor(), TeacherAttendanceStatus.ABSENT, null, null).andExpect(status().isOk());
        cancel(canceledAfterwards);
        String path = "/teacher-attendance/report?instructorId=" + classroom.instructor().getId() + "&from=2026-03-01&to=2026-03-31";

        getWithAuth(preceptor, path)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordedClasses").value(4))
                .andExpect(jsonPath("$.presentHours").value(2.0))
                .andExpect(jsonPath("$.lateHours").value(1.0))
                .andExpect(jsonPath("$.absentHours").value(1.0))
                .andExpect(jsonPath("$.justifiedHours").value(1.0))
                .andExpect(jsonPath("$.scheduledHours").value(5.0))
                .andExpect(jsonPath("$.attendancePercent").value(60.0))
                .andExpect(jsonPath("$.punctualityPercent").value(66.67));
        getWithAuth(classroom.teacher(), "/teacher-attendance/report?from=2026-03-01&to=2026-03-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorId").value(classroom.instructor().getId()))
                .andExpect(jsonPath("$.scheduledHours").value(5.0));
        getWithAuth(preceptor, "/teacher-attendance/report?instructorId=" + classroom.instructor().getId()
                + "&from=2026-03-10&to=2026-03-15")
                .andExpect(jsonPath("$.recordedClasses").value(0))
                .andExpect(jsonPath("$.scheduledHours").value(0.0))
                .andExpect(jsonPath("$.attendancePercent").doesNotExist());
    }

    @Test
    void reportRejectsOtherTeachersMissingInstructorAndInvertedPeriods() throws Exception {
        Classroom classroom = classroom("ta7", "7800010");
        Classroom other = classroom("ta7b", "7800011");
        Person preceptor = persistPerson("ta7.preceptor", "78000107", "PRECEPTOR");

        getWithAuth(classroom.teacher(), "/teacher-attendance/report?instructorId=" + other.instructor().getId()
                + "&from=2026-03-01&to=2026-03-31").andExpect(status().isNotFound());
        getWithAuth(preceptor, "/teacher-attendance/report?from=2026-03-01&to=2026-03-31").andExpect(status().isBadRequest());
        getWithAuth(preceptor, "/teacher-attendance/report?instructorId=" + classroom.instructor().getId()
                + "&from=2026-04-01&to=2026-03-01").andExpect(status().isBadRequest());
        getWithAuth(classroom.student(), "/teacher-attendance/report?from=2026-03-01&to=2026-03-31").andExpect(status().isForbidden());
    }
    @Test
    void presentWithEmptyArrivalTimeAndReasonStoresBothAsNull() throws Exception {
        Classroom classroom = classroom("ta8", "7800012");
        Person preceptor = persistPerson("ta8.preceptor", "78000127", "PRECEPTOR");
        long session = sessionOf(classroom, DAY_ONE, null, null);

        putJson(preceptor, recordPath(session, classroom.instructor()),
                Map.of("status", "PRESENT", "arrivalTime", "", "justificationReason", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrivalTime").doesNotExist())
                .andExpect(jsonPath("$.justificationReason").doesNotExist());

        assertThat(jdbcTemplate.queryForObject("select arrival_time is null and justification_reason is null "
                + "from teacher_attendance where class_session_id = ?", Boolean.class, session)).isTrue();
    }

    @Test
    void justifiedWithEmptyArrivalTimeStoresTheReasonAndNoArrivalTime() throws Exception {
        Classroom classroom = classroom("ta9", "7800013");
        Person preceptor = persistPerson("ta9.preceptor", "78000137", "PRECEPTOR");
        long session = sessionOf(classroom, DAY_ONE, null, null);

        putJson(preceptor, recordPath(session, classroom.instructor()),
                Map.of("status", "JUSTIFIED", "arrivalTime", "", "justificationReason", "Licencia médica"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrivalTime").doesNotExist())
                .andExpect(jsonPath("$.justificationReason").value("Licencia médica"));

        assertThat(jdbcTemplate.queryForObject("select arrival_time is null from teacher_attendance where class_session_id = ?",
                Boolean.class, session)).isTrue();
        assertThat(jdbcTemplate.queryForObject("select justification_reason from teacher_attendance where class_session_id = ?",
                String.class, session)).isEqualTo("Licencia médica");
    }
}
