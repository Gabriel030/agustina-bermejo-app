package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ClassSessionNotesCharacterizationTest extends CourseworkCharacterizationSupport {

    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 3, 2);
    private static final LocalDate SECOND_DAY = LocalDate.of(2026, 3, 9);

    private Classroom classroom(String key, String dniBase) {
        return persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
    }

    private CargarAsistenciaRequest load(LocalDate day, long enrollmentId, String topic, String observations) {
        return new CargarAsistenciaRequest(day,
                List.of(new AttendanceEntry(enrollmentId, AttendanceStatus.PRESENT)), topic, observations);
    }

    private String sessionPath(Classroom classroom, LocalDate day) {
        return "/program-sections/" + classroom.section().getId() + "/class-sessions/" + day;
    }

    private String attendancePath(Classroom classroom) {
        return "/program-sections/" + classroom.section().getId() + "/attendance";
    }

    @Test
    void classSessionOfADateWithoutAttendanceIsReturnedAsScheduledWithoutTopic() throws Exception {
        Classroom classroom = classroom("cs1", "7600001");

        getAs(classroom.teacher(), sessionPath(classroom, FIRST_DAY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.topic").doesNotExist())
                .andExpect(jsonPath("$.observations").doesNotExist());
    }

    @Test
    void loadingAttendanceAgainWithoutTopicKeepsTheTopicAlreadyStored() throws Exception {
        Classroom classroom = classroom("cs2", "7600002");
        long enrollmentId = classroom.enrollment().getId();
        postJson(classroom.teacher(), attendancePath(classroom), load(FIRST_DAY, enrollmentId, "Tema original", "Obs original"))
                .andExpect(status().isCreated());

        postJson(classroom.teacher(), attendancePath(classroom), load(FIRST_DAY, enrollmentId, null, null))
                .andExpect(status().isCreated());

        getAs(classroom.teacher(), sessionPath(classroom, FIRST_DAY))
                .andExpect(jsonPath("$.topic").value("Tema original"))
                .andExpect(jsonPath("$.observations").value("Obs original"));
    }

    @Test
    void loadingAttendanceAgainWithANewTopicReplacesTheStoredTopic() throws Exception {
        Classroom classroom = classroom("cs3", "7600003");
        long enrollmentId = classroom.enrollment().getId();
        postJson(classroom.teacher(), attendancePath(classroom), load(FIRST_DAY, enrollmentId, "Tema original", "Obs original"))
                .andExpect(status().isCreated());

        postJson(classroom.teacher(), attendancePath(classroom), load(FIRST_DAY, enrollmentId, "Tema nuevo", null))
                .andExpect(status().isCreated());

        getAs(classroom.teacher(), sessionPath(classroom, FIRST_DAY))
                .andExpect(jsonPath("$.topic").value("Tema nuevo"))
                .andExpect(jsonPath("$.observations").value("Obs original"));
    }

    @Test
    void loadingAttendanceWithATopicOverTheLimitIsRejectedAsBadRequest() throws Exception {
        Classroom classroom = classroom("cs4", "7600004");

        postJson(classroom.teacher(), attendancePath(classroom),
                load(FIRST_DAY, classroom.enrollment().getId(), "t".repeat(1001), null))
                .andExpect(status().isBadRequest());
    }

    @Test
    void canceledClassRejectsAttendanceAndKeepsTheCanceledStatus() throws Exception {
        Classroom classroom = classroom("cs5", "7600005");
        postEmpty(classroom.teacher(), sessionPath(classroom, SECOND_DAY) + "/cancel").andExpect(status().isOk());

        postJson(classroom.teacher(), attendancePath(classroom), load(SECOND_DAY, classroom.enrollment().getId(), "Tema", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CANCELED"));

        getAs(classroom.teacher(), sessionPath(classroom, SECOND_DAY))
                .andExpect(jsonPath("$.status").value("CANCELED"));
    }

    @Test
    void classSessionOfAnotherSectionLooksNotFoundAndOtherRolesAreForbidden() throws Exception {
        Classroom classroom = classroom("cs6", "7600006");
        Classroom other = classroom("cs6b", "7600007");
        Person preceptor = persistPerson("cs6.preceptor", "76000067", "PRECEPTOR");

        getAs(other.teacher(), sessionPath(classroom, FIRST_DAY)).andExpect(status().isNotFound());
        getAs(preceptor, sessionPath(classroom, FIRST_DAY)).andExpect(status().isForbidden());
    }
}
