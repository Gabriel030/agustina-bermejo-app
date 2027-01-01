package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.api.CourseEditionInstallmentsPort;
import com.red_escuela.backend.academicstructure.api.CourseOccupiedSeatsPort;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.red_escuela.backend.shared.audit.AuditAction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CourseEditionEditingIT extends AbstractIntegrationTest {

    private static final int YEAR = 2043;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CourseOccupiedSeatsPort occupiedSeats;

    @MockitoBean
    private CourseEditionInstallmentsPort installments;

    private CycleTestFixtures fixtures;
    private AcademicOfferingCycle cycle;
    private CourseSubjectSection section;
    private Classroom classroom;

    @BeforeEach
    void setUp() {
        fixtures = new CycleTestFixtures(entityManager);
        var term = fixtures.term(YEAR);
        var course = fixtures.course(term);
        cycle = fixtures.courseCycle(course, term, AcademicOfferingCycleStatus.APPROVED);
        cycle.setCapacity(20);
        cycle.setCoursePeriod(new CourseEditionPeriod(LocalDate.of(YEAR, 4, 1), LocalDate.of(YEAR, 8, 31), null, null));
        section = fixtures.courseSection(course, term, cycle);
        classroom = fixtures.classroom(30);
        fixtures.courseSlot(section, classroom, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(10, 0));
        entityManager.flush();
    }

    @Test
    void directorChangesModalityCapacityAndDatesAndSectionsFollow() throws Exception {
        editSettings("DIRECTOR", """
                {"teachingMode":"HYBRID","capacity":25,"startDate":"%d-04-08"}""".formatted(YEAR))
                .andExpect(status().isOk());

        assertThat(cycle.getTeachingMode().name()).isEqualTo("HYBRID");
        assertThat(cycle.getCapacity()).isEqualTo(25);
        assertThat(section.getCapacity()).isEqualTo(25);
        assertThat(cycle.getCoursePeriod().getStartDate()).isEqualTo(LocalDate.of(YEAR, 4, 8));
        assertThat(cycle.getCoursePeriod().getEndDate()).isEqualTo(LocalDate.of(YEAR, 8, 31));
    }

    @Test
    void preceptorCannotChangeTheDatesOfAnApprovedEdition() throws Exception {
        editSettings("PRECEPTOR", "{\"endDate\":\"%d-09-30\"}".formatted(YEAR)).andExpect(status().isForbidden());

        assertThat(cycle.getCoursePeriod().getEndDate()).isEqualTo(LocalDate.of(YEAR, 8, 31));
        editSettings("PRECEPTOR", "{\"capacity\":22}").andExpect(status().isOk());
    }

    @Test
    void preceptorChangesTheDatesOfADraftEdition() throws Exception {
        cycle.setStatus(AcademicOfferingCycleStatus.DRAFT);
        entityManager.flush();

        editSettings("PRECEPTOR", "{\"endDate\":\"%d-09-30\"}".formatted(YEAR)).andExpect(status().isOk());
    }

    @Test
    void directorClosesTheRegistrationOnceAndTheReasonIsAudited() throws Exception {
        closeRegistration("SUBDIRECTOR", "{\"reason\":\"Cupo de docentes completo\"}").andExpect(status().isOk());

        assertThat(cycle.isRegistrationOpenAt(LocalDateTime.now())).isFalse();
        assertThat(entityManager.createQuery("select a.reason from AuditLogEntry a where a.entityId = :id and a.action = :action", String.class)
                .setParameter("id", cycle.getId())
                .setParameter("action", AuditAction.COURSE_REGISTRATION_CLOSED)
                .getResultList()).containsExactly("Cupo de docentes completo");

        closeRegistration("DIRECTOR", "{\"reason\":\"Otra vez\"}").andExpect(status().isConflict());
    }

    @Test
    void preceptorCannotCloseTheRegistration() throws Exception {
        closeRegistration("PRECEPTOR", "{\"reason\":\"x\"}").andExpect(status().isForbidden());

        assertThat(cycle.getCoursePeriod().getRegistrationEnd()).isNull();
    }

    @Test
    void closingTheRegistrationBeforeItOpensMovesTheOpeningBack() throws Exception {
        cycle.setCoursePeriod(new CourseEditionPeriod(LocalDate.of(YEAR, 4, 1), LocalDate.of(YEAR, 8, 31),
                LocalDateTime.of(YEAR, 1, 1, 0, 0), LocalDateTime.of(YEAR, 3, 1, 0, 0)));
        entityManager.flush();

        closeRegistration("DIRECTOR", "{\"reason\":\"x\"}").andExpect(status().isOk());

        assertThat(cycle.getCoursePeriod().getRegistrationStart()).isEqualTo(cycle.getCoursePeriod().getRegistrationEnd());
    }

    @Test
    void registrationOfADraftEditionCannotBeClosed() throws Exception {
        cycle.setStatus(AcademicOfferingCycleStatus.DRAFT);
        entityManager.flush();

        closeRegistration("DIRECTOR", "{\"reason\":\"x\"}").andExpect(status().isConflict());
    }

    @Test
    void closingTheRegistrationRequiresAReason() throws Exception {
        closeRegistration("DIRECTOR", "{\"reason\":\" \"}").andExpect(status().isBadRequest());
    }

    @Test
    void capacityCannotGoBelowTheOccupiedSeats() throws Exception {
        when(occupiedSeats.countOccupiedSeatsByEdition(anyCollection())).thenReturn(Map.of(cycle.getId(), 12L));

        editSettings("DIRECTOR", "{\"capacity\":11}").andExpect(status().isConflict());

        assertThat(cycle.getCapacity()).isEqualTo(20);
    }

    @Test
    void capacityCanGoDownToTheOccupiedSeats() throws Exception {
        when(occupiedSeats.countOccupiedSeatsByEdition(anyCollection())).thenReturn(Map.of(cycle.getId(), 12L));

        editSettings("SUBDIRECTOR", "{\"capacity\":12}").andExpect(status().isOk());

        assertThat(cycle.getCapacity()).isEqualTo(12);
    }

    @Test
    void capacityCannotExceedTheClassroomOfTheSchedule() throws Exception {
        editSettings("PRECEPTOR", "{\"capacity\":31}").andExpect(status().is4xxClientError());
    }

    @Test
    void startCannotChangeWhenInstallmentsWereIssued() throws Exception {
        when(installments.hasIssuedInstallments(cycle.getId())).thenReturn(true);

        editSettings("SUBDIRECTOR", "{\"startDate\":\"%d-04-08\"}".formatted(YEAR)).andExpect(status().isConflict());
        editSettings("SUBDIRECTOR", "{\"endDate\":\"%d-09-30\"}".formatted(YEAR)).andExpect(status().isOk());
    }

    @Test
    void startCannotChangeOnceTheEditionStarted() throws Exception {
        cycle.setCoursePeriod(new CourseEditionPeriod(LocalDate.of(2020, 4, 1), LocalDate.of(YEAR, 8, 31), null, null));
        entityManager.flush();

        editSettings("SUBDIRECTOR", "{\"startDate\":\"2020-05-01\"}").andExpect(status().isConflict());
        editSettings("SUBDIRECTOR", "{\"startDate\":\"2020-04-01\",\"capacity\":22}").andExpect(status().isOk());
    }

    @Test
    void endCannotBeBeforeStart() throws Exception {
        editSettings("SUBDIRECTOR", "{\"endDate\":\"%d-03-01\"}".formatted(YEAR)).andExpect(status().isBadRequest());
    }

    @Test
    void teacherCannotEditSettingsNorSchedule() throws Exception {
        editSettings("DOCENTE", "{\"capacity\":22}").andExpect(status().isForbidden());
        editSchedule("DOCENTE").andExpect(status().isForbidden());
    }

    @Test
    void scheduleOfADraftEditionIsReplacedDirectly() throws Exception {
        cycle.setStatus(AcademicOfferingCycleStatus.DRAFT);
        entityManager.flush();

        editSchedule("PRECEPTOR").andExpect(status().isNoContent());

        List<SectionScheduleSlot> slots = entityManager.createQuery(
                        "select s from SectionScheduleSlot s where s.courseSection = :section", SectionScheduleSlot.class)
                .setParameter("section", section)
                .getResultList();
        assertThat(slots).extracting(SectionScheduleSlot::getDayOfWeek).containsExactly(DayOfWeek.FRIDAY);
    }

    @Test
    void scheduleOfAnApprovedEditionNeedsTheModificationCircuit() throws Exception {
        editSchedule("PRECEPTOR").andExpect(status().isConflict());
    }

    private ResultActions editSettings(String role, String body) throws Exception {
        return mockMvc.perform(put("/academic-offering-cycles/{id}/course-settings", cycle.getId())
                .header("Authorization", "Bearer " + token(role))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions closeRegistration(String role, String body) throws Exception {
        return mockMvc.perform(post("/academic-offering-cycles/{id}/close-registration", cycle.getId())
                .header("Authorization", "Bearer " + token(role))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions editSchedule(String role) throws Exception {
        return mockMvc.perform(put("/course-sections/{id}/schedule", section.getId())
                .header("Authorization", "Bearer " + token(role))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"slots":[{"classroomId":%d,"dayOfWeek":"FRIDAY","startTime":"14:00","endTime":"16:00"}]}"""
                        .formatted(classroom.getId())));
    }

    private String token(String roleName) {
        Person person = fixtures.person();
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }
}
