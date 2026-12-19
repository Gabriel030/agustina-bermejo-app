package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.attendance.api.AttendanceStandingReader;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.dto.ReinstateEnrollmentRequest;
import com.red_escuela.backend.attendance.dto.UpdateReinstatementSettingRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReinstatementHttpTest extends CourseworkCharacterizationSupport {

    private static final LocalDate[] DAYS = {
            LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 23)};

    @Autowired
    private AttendanceStandingReader standingReader;

    private Classroom freeClassroom(String key, String dniBase) throws Exception {
        Classroom classroom = persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
        AttendanceStatus[] statuses = {AttendanceStatus.ABSENT, AttendanceStatus.ABSENT, AttendanceStatus.ABSENT, AttendanceStatus.PRESENT};
        for (int index = 0; index < DAYS.length; index++) {
            postJson(classroom.teacher(), "/program-sections/" + classroom.section().getId() + "/attendance",
                    new CargarAsistenciaRequest(DAYS[index],
                            List.of(new AttendanceEntry(classroom.enrollment().getId(), statuses[index])), "Tema", null))
                    .andExpect(status().isCreated());
        }
        entityManager.flush();
        return classroom;
    }

    private String path(Classroom classroom) {
        return "/program-section-enrollments/" + classroom.enrollment().getId() + "/reinstatement";
    }

    @Test
    void reinstatementIsDisabledUntilTheDirectorConfiguresALimit() throws Exception {
        Classroom classroom = freeClassroom("rh1", "8100001");
        Person director = persistPerson("rh1.director", "81000017", "DIRECTOR");

        mockMvc.perform(get("/attendance/reinstatement-settings").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        postJson(director, path(classroom), new ReinstateEnrollmentRequest("Certificado médico"))
                .andExpect(status().isConflict());
    }

    @Test
    void theDirectorReinstatesAFreeStudentWithAReasonAndTheStudentStopsBeingFree() throws Exception {
        Classroom classroom = freeClassroom("rh2", "8100002");
        Person director = persistPerson("rh2.director", "81000027", "DIRECTOR");
        putJson(director, "/attendance/reinstatement-settings", new UpdateReinstatementSettingRequest(1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.maxPerStudentAndCycle").value(1));
        assertThat(standingReader.readProgramEnrollmentStanding(classroom.enrollment().getId()).exceedsAbsenceLimit()).isTrue();

        postJson(director, path(classroom), new ReinstateEnrollmentRequest("  ")).andExpect(status().isUnprocessableEntity());
        postJson(director, path(classroom), new ReinstateEnrollmentRequest("Certificado médico"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reason").value("Certificado médico"));
        postJson(director, path(classroom), new ReinstateEnrollmentRequest("Otra vez")).andExpect(status().isConflict());
        mockMvc.perform(get(path(classroom)).header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reinstatedById").value(director.getId()));

        entityManager.clear();
        var standing = standingReader.readProgramEnrollmentStanding(classroom.enrollment().getId());
        assertThat(standing.exceedsAbsenceLimit()).isFalse();
        assertThat(standing.reinstated()).isTrue();
    }

    @Test
    void aStudentWhoIsNotFreeCannotBeReinstated() throws Exception {
        Classroom classroom = persistClassroom("rh3", "8100003", persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
        Person director = persistPerson("rh3.director", "81000037", "DIRECTOR");
        putJson(director, "/attendance/reinstatement-settings", new UpdateReinstatementSettingRequest(2)).andExpect(status().isOk());

        postJson(director, path(classroom), new ReinstateEnrollmentRequest("Certificado médico")).andExpect(status().isConflict());
    }

    @Test
    void onlyDirectorAndSubdirectorReinstateAndOnlyTheDirectorConfigures() throws Exception {
        Classroom classroom = freeClassroom("rh4", "8100004");
        Person director = persistPerson("rh4.director", "81000047", "DIRECTOR");
        Person subdirector = persistPerson("rh4.sub", "81000048", "SUBDIRECTOR");
        Person preceptor = persistPerson("rh4.prec", "81000049", "PRECEPTOR");
        putJson(director, "/attendance/reinstatement-settings", new UpdateReinstatementSettingRequest(1)).andExpect(status().isOk());

        putJson(subdirector, "/attendance/reinstatement-settings", new UpdateReinstatementSettingRequest(5)).andExpect(status().isForbidden());
        putJson(director, "/attendance/reinstatement-settings", new UpdateReinstatementSettingRequest(0)).andExpect(status().isBadRequest());
        postJson(preceptor, path(classroom), new ReinstateEnrollmentRequest("Motivo")).andExpect(status().isForbidden());
        postJson(classroom.teacher(), path(classroom), new ReinstateEnrollmentRequest("Motivo")).andExpect(status().isForbidden());
        postJson(classroom.student(), path(classroom), new ReinstateEnrollmentRequest("Motivo")).andExpect(status().isForbidden());
        postJson(subdirector, path(classroom), new ReinstateEnrollmentRequest("Motivo")).andExpect(status().isCreated());
    }
}
