package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.dto.UpdateAttendanceRiskThresholdSettingRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.identity.api.StudentAttendanceRiskPort;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AttendanceRiskThresholdHttpTest extends CourseworkCharacterizationSupport {

    private static final String PATH = "/attendance/risk-threshold-settings";

    @Autowired
    private StudentAttendanceRiskPort riskPort;

    private static UpdateAttendanceRiskThresholdSettingRequest request(String points) {
        return new UpdateAttendanceRiskThresholdSettingRequest(Percentage.ofPoints(new BigDecimal(points)));
    }

    private Classroom classroomWithOneAbsenceInEightClasses(String key, String dniBase) throws Exception {
        Classroom classroom = persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
        LocalDate firstDay = LocalDate.of(2026, 3, 2);
        for (int index = 0; index < 8; index++) {
            AttendanceStatus status = index == 0 ? AttendanceStatus.ABSENT : AttendanceStatus.PRESENT;
            postJson(classroom.teacher(), "/program-sections/" + classroom.section().getId() + "/attendance",
                    new CargarAsistenciaRequest(firstDay.plusWeeks(index),
                            List.of(new AttendanceEntry(classroom.enrollment().getId(), status)), "Tema", null))
                    .andExpect(status().isCreated());
        }
        entityManager.flush();
        return classroom;
    }

    @Test
    void givenNoChange_whenTheDirectorReadsTheSetting_thenItIsEightyPercent() throws Exception {
        Person director = persistPerson("rt1.director", "82000017", "DIRECTOR");

        mockMvc.perform(get(PATH).header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nearLimitPercent").value(80));
    }

    @Test
    void givenADirectorChange_whenReadingAgain_thenTheNewValueIsReturnedAndTheChangeIsAudited() throws Exception {
        Person director = persistPerson("rt2.director", "82000027", "DIRECTOR");

        putJson(director, PATH, request("60")).andExpect(status().isOk()).andExpect(jsonPath("$.nearLimitPercent").value(60));

        mockMvc.perform(get(PATH).header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.nearLimitPercent").value(60));
        Integer audited = jdbcTemplate.queryForObject(
                "select count(*) from audit_log where action = 'ATTENDANCE_RISK_THRESHOLD_CHANGED' and before_value = 'nearLimitPercent=80' and after_value = 'nearLimitPercent=60'",
                Integer.class);
        assertThat(audited).isEqualTo(1);
    }

    @Test
    void givenTheBoundsOfTheRange_whenSaving_thenOneAndOneHundredAreAcceptedAndOutsideValuesAreRejected() throws Exception {
        Person director = persistPerson("rt3.director", "82000037", "DIRECTOR");

        putJson(director, PATH, request("1")).andExpect(status().isOk());
        putJson(director, PATH, request("100")).andExpect(status().isOk());
        putJson(director, PATH, Map.of("nearLimitPercent", 0.5)).andExpect(status().isBadRequest());
        putJson(director, PATH, Map.of("nearLimitPercent", 0)).andExpect(status().isBadRequest());
        putJson(director, PATH, Map.of("nearLimitPercent", 101)).andExpect(status().isBadRequest());
    }

    @Test
    void givenDifferentRoles_whenSaving_thenDirectorAndSubdirectorCanAndOthersCannot() throws Exception {
        Person subdirector = persistPerson("rt4.sub", "82000048", "SUBDIRECTOR");
        Person preceptor = persistPerson("rt4.prec", "82000049", "PRECEPTOR");
        Person administrative = persistPerson("rt4.adm", "82000050", "ADMINISTRATIVO");

        putJson(subdirector, PATH, request("70")).andExpect(status().isOk());
        putJson(preceptor, PATH, request("70")).andExpect(status().isForbidden());
        putJson(administrative, PATH, request("70")).andExpect(status().isForbidden());
    }

    @Test
    void givenALowerThreshold_whenClassifyingAStudentWithHalfOfTheAllowedAbsences_thenTheStudentBecomesNearLimit() throws Exception {
        Classroom classroom = classroomWithOneAbsenceInEightClasses("rt5", "8200005");
        Person director = persistPerson("rt5.director", "82000057", "DIRECTOR");
        Long studentId = classroom.enrollment().getStudent().getId();

        assertThat(riskPort.riskByStudent(List.of(studentId)).get(studentId)).isEqualTo(StudentAttendanceRisk.NONE);

        putJson(director, PATH, request("50")).andExpect(status().isOk());

        assertThat(riskPort.riskByStudent(List.of(studentId)).get(studentId)).isEqualTo(StudentAttendanceRisk.NEAR_LIMIT);
    }
}
