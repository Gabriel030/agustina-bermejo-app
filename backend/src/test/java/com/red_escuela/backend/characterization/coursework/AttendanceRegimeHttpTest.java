package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;
import com.red_escuela.backend.academicstructure.dto.UpdateAttendanceRegimeRequest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AttendanceRegimeHttpTest extends CourseworkCharacterizationSupport {

    private long programIdOf(Classroom classroom) {
        return classroom.programEnrollment().getProgram().getId();
    }

    private Classroom classroom(String key, String dniBase) {
        return persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
    }

    @Test
    void everyProgramStartsPerClassWithoutAClassHourDuration() throws Exception {
        Classroom classroom = classroom("ar1", "7900001");
        Person director = persistPerson("ar1.director", "79000017", "DIRECTOR");

        mockMvc.perform(get("/programs/" + programIdOf(classroom) + "/attendance-regime")
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regime").value("PER_CLASS"))
                .andExpect(jsonPath("$.classHourMinutes").doesNotExist());
    }

    @Test
    void theDirectorSwitchesToPerHourOnlyWithAClassHourDuration() throws Exception {
        Classroom classroom = classroom("ar2", "7900002");
        Person director = persistPerson("ar2.director", "79000027", "DIRECTOR");
        String path = "/programs/" + programIdOf(classroom) + "/attendance-regime";

        putJson(director, path, new UpdateAttendanceRegimeRequest(AttendanceRegime.PER_HOUR, null))
                .andExpect(status().isUnprocessableEntity());
        putJson(director, path, new UpdateAttendanceRegimeRequest(AttendanceRegime.PER_HOUR, 0))
                .andExpect(status().isUnprocessableEntity());
        putJson(director, path, new UpdateAttendanceRegimeRequest(AttendanceRegime.PER_HOUR, 241))
                .andExpect(status().isUnprocessableEntity());
        putJson(director, path, new UpdateAttendanceRegimeRequest(AttendanceRegime.PER_HOUR, 40))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regime").value("PER_HOUR"))
                .andExpect(jsonPath("$.classHourMinutes").value(40));
        putJson(director, path, new UpdateAttendanceRegimeRequest(AttendanceRegime.PER_CLASS, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regime").value("PER_CLASS"));
    }

    @Test
    void directorSubdirectorAdministrativeAndPreceptorReadTheRegimeButTeacherAndStudentCannot() throws Exception {
        Classroom classroom = classroom("ar4", "7900004");
        String path = "/programs/" + programIdOf(classroom) + "/attendance-regime";

        for (String role : new String[] {"DIRECTOR", "SUBDIRECTOR", "PRECEPTOR", "ADMINISTRATIVO"}) {
            Person actor = persistPerson("ar4." + role.toLowerCase(), "7900004" + role.length(), role);
            mockMvc.perform(get(path).header("Authorization", bearer(actor)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.regime").value("PER_CLASS"));
        }
        Person teacher = persistPerson("ar4.docente", "79000047", "DOCENTE");
        mockMvc.perform(get(path).header("Authorization", bearer(teacher))).andExpect(status().isForbidden());
        mockMvc.perform(get(path).header("Authorization", bearer(classroom.student()))).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheDirectorConfiguresTheRegime() throws Exception {
        Classroom classroom = classroom("ar3", "7900003");
        String path = "/programs/" + programIdOf(classroom) + "/attendance-regime";
        var request = new UpdateAttendanceRegimeRequest(AttendanceRegime.PER_HOUR, 40);

        for (String role : new String[] {"SUBDIRECTOR", "PRECEPTOR", "ADMINISTRATIVO", "DOCENTE"}) {
            Person actor = persistPerson("ar3." + role.toLowerCase(), "7900003" + role.length(), role);
            putJson(actor, path, request).andExpect(status().isForbidden());
        }
        putJson(classroom.student(), path, request).andExpect(status().isForbidden());
    }
}
