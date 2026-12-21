package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.attendance.api.AttendanceStanding;
import com.red_escuela.backend.attendance.api.AttendanceStandingReader;
import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import com.red_escuela.backend.attendance.dto.AssignAbsenceTypeRequest;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.dto.SaveAbsenceTypeRequest;
import com.red_escuela.backend.attendance.dto.SetAbsenceTypeActiveRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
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

class AbsenceTypeHttpTest extends CourseworkCharacterizationSupport {

    private static final LocalDate[] DAYS = {
            LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 23)};

    @Autowired
    private AttendanceStandingReader standingReader;
    @Autowired
    private AttendanceRepository attendanceRepository;

    private Classroom classroomWithThreeAbsences(String key, String dniBase) throws Exception {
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

    private Long attendanceId(Classroom classroom, int day) {
        return attendanceRepository.findByProgramSubjectSectionEnrollmentIdAndClassDate(classroom.enrollment().getId(), DAYS[day])
                .orElseThrow().getId();
    }

    private Long createType(Person director, String name, String weight) throws Exception {
        String body = postJson(director, "/attendance/absence-types", new SaveAbsenceTypeRequest(name, new BigDecimal(weight)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(body, AbsenceTypeResponse.class).id();
    }

    private AttendanceStanding standing(Classroom classroom) {
        entityManager.flush();
        entityManager.clear();
        return standingReader.readProgramEnrollmentStanding(classroom.enrollment().getId());
    }

    @Test
    void theSeededTypeKeepsTheCurrentBehaviourAndAbsencesWithoutTypeCountFully() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at1", "8200001");
        Person director = persistPerson("at1.director", "82000017", "DIRECTOR");

        mockMvc.perform(get("/attendance/absence-types").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Injustificada')].weight").value(1.0))
                .andExpect(jsonPath("$[?(@.name == 'Injustificada')].countsAsAbsence").value(true));
        AttendanceStanding standing = standing(classroom);
        assertThat(standing.countableAbsences()).isEqualTo(3);
        assertThat(standing.absencePercent().points()).isEqualByComparingTo("75");
        assertThat(standing.exceedsAbsenceLimit()).isTrue();
    }

    @Test
    void aTypeThatDoesNotCountRemovesTheAbsenceFromTheStanding() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at2", "8200002");
        Person director = persistPerson("at2.director", "82000027", "DIRECTOR");
        Long notCounted = createType(director, "Examen", "0");

        putJson(director, "/attendance/" + attendanceId(classroom, 0) + "/absence-type", new AssignAbsenceTypeRequest(notCounted))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.absenceTypeName").value("Examen"));
        putJson(director, "/attendance/" + attendanceId(classroom, 1) + "/absence-type", new AssignAbsenceTypeRequest(notCounted))
                .andExpect(status().isOk());

        AttendanceStanding standing = standing(classroom);
        assertThat(standing.countableAbsences()).isEqualTo(1);
        assertThat(standing.absencePercent().points()).isEqualByComparingTo("25");
        assertThat(standing.exceedsAbsenceLimit()).isFalse();
        assertThat(standing.remainingAbsences()).isZero();
    }

    @Test
    void aHalfWeightTypeCountsAsHalfAnAbsence() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at3", "8200003");
        Person director = persistPerson("at3.director", "82000037", "DIRECTOR");
        Long half = createType(director, "Enfermedad", "0.5");
        Long notCounted = createType(director, "Duelo", "0");

        putJson(director, "/attendance/" + attendanceId(classroom, 0) + "/absence-type", new AssignAbsenceTypeRequest(notCounted))
                .andExpect(status().isOk());
        putJson(director, "/attendance/" + attendanceId(classroom, 1) + "/absence-type", new AssignAbsenceTypeRequest(half))
                .andExpect(status().isOk());

        AttendanceStanding standing = standing(classroom);
        assertThat(standing.absencePercent().points()).isEqualByComparingTo("37.5");
        assertThat(standing.exceedsAbsenceLimit()).isTrue();
        assertThat(standing.countableAbsences()).isEqualTo(2);
    }

    @Test
    void theEnrollmentAttendanceListCarriesTheAssignedType() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at8", "8200008");
        Person director = persistPerson("at8.director", "82000087", "DIRECTOR");
        Long half = createType(director, "Enfermedad", "0.5");
        Long attendanceId = attendanceId(classroom, 0);

        putJson(director, "/attendance/" + attendanceId + "/absence-type", new AssignAbsenceTypeRequest(half))
                .andExpect(status().isOk());

        mockMvc.perform(get("/section-enrollments/" + classroom.enrollment().getId() + "/attendance")
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + attendanceId + ")].absenceTypeId").value(half.intValue()))
                .andExpect(jsonPath("$[?(@.id == " + attendanceId + ")].absenceTypeName").value("Enfermedad"));
    }

    @Test
    void clearingTheTypeBringsTheAbsenceBackToFullWeight() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at4", "8200004");
        Person director = persistPerson("at4.director", "82000047", "DIRECTOR");
        Long notCounted = createType(director, "Examen", "0");
        String path = "/attendance/" + attendanceId(classroom, 0) + "/absence-type";

        putJson(director, path, new AssignAbsenceTypeRequest(notCounted)).andExpect(status().isOk());
        assertThat(standing(classroom).countableAbsences()).isEqualTo(2);
        putJson(director, path, new AssignAbsenceTypeRequest(null)).andExpect(status().isOk());
        assertThat(standing(classroom).countableAbsences()).isEqualTo(3);
    }

    @Test
    void aTypeInUseCannotChangeWeightAndWhenDeactivatedKeepsTheHistoryButCannotBeAssignedAgain() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at5", "8200005");
        Person director = persistPerson("at5.director", "82000057", "DIRECTOR");
        Long typeId = createType(director, "Certificado", "0.5");
        putJson(director, "/attendance/" + attendanceId(classroom, 0) + "/absence-type", new AssignAbsenceTypeRequest(typeId))
                .andExpect(status().isOk());

        putJson(director, "/attendance/absence-types/" + typeId, new SaveAbsenceTypeRequest("Certificado médico", new BigDecimal("0.5")))
                .andExpect(status().isOk());
        putJson(director, "/attendance/absence-types/" + typeId, new SaveAbsenceTypeRequest("Certificado médico", BigDecimal.ONE))
                .andExpect(status().isConflict());
        putJson(director, "/attendance/absence-types/" + typeId + "/active", new SetAbsenceTypeActiveRequest(false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        putJson(director, "/attendance/" + attendanceId(classroom, 1) + "/absence-type", new AssignAbsenceTypeRequest(typeId))
                .andExpect(status().isConflict());
        putJson(director, "/attendance/" + attendanceId(classroom, 0) + "/absence-type", new AssignAbsenceTypeRequest(typeId))
                .andExpect(status().isOk());
        assertThat(standing(classroom).absencePercent().points()).isEqualByComparingTo("62.5");
    }

    @Test
    void aTypeCannotBeAssignedToAPresentAndNamesMustBeUnique() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at6", "8200006");
        Person director = persistPerson("at6.director", "82000067", "DIRECTOR");
        Long typeId = createType(director, "Licencia", "0");

        putJson(director, "/attendance/" + attendanceId(classroom, 3) + "/absence-type", new AssignAbsenceTypeRequest(typeId))
                .andExpect(status().isUnprocessableEntity());
        postJson(director, "/attendance/absence-types", new SaveAbsenceTypeRequest("licencia", BigDecimal.ONE))
                .andExpect(status().isConflict());
        postJson(director, "/attendance/absence-types", new SaveAbsenceTypeRequest("Otra", new BigDecimal("1.5")))
                .andExpect(status().isBadRequest());
        postJson(director, "/attendance/absence-types", new SaveAbsenceTypeRequest(" ", BigDecimal.ONE))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheDirectorManagesTheCatalogAndPreceptorAndSubdirectorAssign() throws Exception {
        Classroom classroom = classroomWithThreeAbsences("at7", "8200007");
        Person director = persistPerson("at7.director", "82000077", "DIRECTOR");
        Person subdirector = persistPerson("at7.sub", "82000078", "SUBDIRECTOR");
        Person preceptor = persistPerson("at7.prec", "82000079", "PRECEPTOR");
        Long typeId = createType(director, "Trámite", "0.5");
        String path = "/attendance/" + attendanceId(classroom, 0) + "/absence-type";

        postJson(subdirector, "/attendance/absence-types", new SaveAbsenceTypeRequest("Otro", BigDecimal.ONE)).andExpect(status().isForbidden());
        putJson(preceptor, "/attendance/absence-types/" + typeId + "/active", new SetAbsenceTypeActiveRequest(false)).andExpect(status().isForbidden());
        putJson(classroom.teacher(), path, new AssignAbsenceTypeRequest(typeId)).andExpect(status().isForbidden());
        putJson(classroom.student(), path, new AssignAbsenceTypeRequest(typeId)).andExpect(status().isForbidden());
        putJson(preceptor, path, new AssignAbsenceTypeRequest(typeId)).andExpect(status().isOk());
        putJson(subdirector, path, new AssignAbsenceTypeRequest(typeId)).andExpect(status().isOk());
        mockMvc.perform(get("/attendance/absence-types").header("Authorization", bearer(preceptor))).andExpect(status().isOk());
        mockMvc.perform(get("/attendance/absence-types").header("Authorization", bearer(classroom.teacher()))).andExpect(status().isForbidden());
    }
}
