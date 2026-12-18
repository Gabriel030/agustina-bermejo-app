package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentRaceFixtures;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CurriculumPlanIntermediateTitleControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ProgramSubjectRepository programSubjectRepository;
    @Autowired
    private CurriculumPlanIntermediateTitleRepository titleRepository;

    private Program program;
    private CurriculumPlan plan;
    private List<ProgramSubject> entries;

    @BeforeEach
    void seed() {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        program = fixtures.program();
        fixtures.subjectInPlanOf(program);
        fixtures.subjectInPlanOf(program);
        fixtures.subjectInPlanOf(program);
        entityManager.flush();
        plan = TestCurriculumPlans.planOf(program);
        entries = programSubjectRepository.findByPlanIdOrderById(plan.getId());
    }

    private String token(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("title-" + roleName.toLowerCase() + "-" + System.nanoTime());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private String body(String name, String validTo, Integer minCredits, Long... subjectIds) {
        return "{\"name\":\"" + name + "\",\"validFrom\":\"2026-03-01\","
                + (validTo == null ? "" : "\"validTo\":\"" + validTo + "\",")
                + (minCredits == null ? "" : "\"minCredits\":" + minCredits + ",")
                + "\"programSubjectIds\":" + java.util.Arrays.toString(subjectIds) + "}";
    }

    private ResultActions create(String token, Long planId, String body) throws Exception {
        return mockMvc.perform(post("/curriculum-plans/{id}/intermediate-titles", planId)
                .contentType(MediaType.APPLICATION_JSON).header("Authorization", token).content(body));
    }

    @Test
    void directorCreatesATitleWithSubjectsAndCreditsAndListsIt() throws Exception {
        String token = token("DIRECTOR");

        create(token, plan.getId(), body("Técnico en Enfermería", "2030-12-31", 8, entries.get(0).getId(), entries.get(1).getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Técnico en Enfermería"))
                .andExpect(jsonPath("$.minCredits").value(8))
                .andExpect(jsonPath("$.validTo").value("2030-12-31"))
                .andExpect(jsonPath("$.subjects.length()").value(2))
                .andExpect(jsonPath("$.subjects[0].subjectName").isNotEmpty());

        mockMvc.perform(get("/curriculum-plans/{id}/intermediate-titles", plan.getId()).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void subdirectorCanManageTitlesButAdministrativeAndTeacherCannot() throws Exception {
        String payload = body("Técnico", null, 4);

        create(token("SUBDIRECTOR"), plan.getId(), payload).andExpect(status().isCreated());
        create(token("ADMINISTRATIVO"), plan.getId(), payload).andExpect(status().isForbidden());
        create(token("DOCENTE"), plan.getId(), payload).andExpect(status().isForbidden());
    }

    @Test
    void subjectFromAnotherPlanIsRejectedWith422() throws Exception {
        Program other = new CycleTestFixtures(entityManager).program();
        new CycleTestFixtures(entityManager).subjectInPlanOf(other);
        entityManager.flush();
        Long foreignEntryId = programSubjectRepository
                .findByPlanIdOrderById(TestCurriculumPlans.planOf(other).getId()).get(0).getId();

        create(token("DIRECTOR"), plan.getId(), body("Técnico", null, null, foreignEntryId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_SUBJECT_OUTSIDE_PLAN"));
        assertThat(titleRepository.findByPlanIdAndActiveTrueOrderById(plan.getId())).isEmpty();
    }

    @Test
    void invertedValidityIsRejectedWith422() throws Exception {
        create(token("DIRECTOR"), plan.getId(), body("Técnico", "2026-02-01", 4))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_INTERMEDIATE_TITLE_VALIDITY"));
    }

    @Test
    void titleWithoutSubjectsNorCreditsIsRejectedWith422() throws Exception {
        create(token("DIRECTOR"), plan.getId(), body("Técnico", null, null))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_WITHOUT_REQUIREMENTS"));
    }

    @Test
    void blankNameFailsValidation() throws Exception {
        create(token("DIRECTOR"), plan.getId(), body("   ", null, 4)).andExpect(status().isBadRequest());
    }

    @Test
    void resolutionIsStoredTrimmedAndReturnedAndBlankMeansNone() throws Exception {
        String token = token("DIRECTOR");

        create(token, plan.getId(), body("Técnico", null, 4).replace("\"validFrom\"", "\"resolution\":\"  Res. 55/26  \",\"validFrom\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resolution").value("Res. 55/26"));
        create(token, plan.getId(), body("Otro", null, 4).replace("\"validFrom\"", "\"resolution\":\"   \",\"validFrom\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resolution").doesNotExist());
    }

    @Test
    void resolutionWithLineBreakOrOverTheLimitFailsValidation() throws Exception {
        String token = token("DIRECTOR");

        create(token, plan.getId(), body("Técnico", null, 4).replace("\"validFrom\"", "\"resolution\":\"a\\nb\",\"validFrom\""))
                .andExpect(status().isBadRequest());
        create(token, plan.getId(), body("Técnico", null, 4).replace("\"validFrom\"", "\"resolution\":\"" + "x".repeat(121) + "\",\"validFrom\""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void activePlanWithEnrolledStudentsRejectsEveryChangeWith409() throws Exception {
        String token = token("DIRECTOR");
        Long titleId = titleIdOf(create(token, plan.getId(), body("Técnico", null, 4)).andReturn().getResponse().getContentAsString());
        new ProgramEnrollmentRaceFixtures(entityManager).programEnrollment(program);
        entityManager.flush();

        create(token, plan.getId(), body("Otro", null, 4))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_LOCKED"));
        mockMvc.perform(put("/curriculum-plans/{id}/intermediate-titles/{titleId}", plan.getId(), titleId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token).content(body("Cambiado", null, 6)))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/curriculum-plans/{id}/intermediate-titles/{titleId}", plan.getId(), titleId)
                        .header("Authorization", token))
                .andExpect(status().isConflict());
    }

    @Test
    void updateChangesTheTitleAndDeleteRetiresItFromTheList() throws Exception {
        String token = token("DIRECTOR");
        Long titleId = titleIdOf(create(token, plan.getId(), body("Técnico", null, 4)).andReturn().getResponse().getContentAsString());

        mockMvc.perform(put("/curriculum-plans/{id}/intermediate-titles/{titleId}", plan.getId(), titleId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content(body("Técnico superior", null, null, entries.get(2).getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Técnico superior"))
                .andExpect(jsonPath("$.minCredits").doesNotExist())
                .andExpect(jsonPath("$.subjects.length()").value(1));

        mockMvc.perform(delete("/curriculum-plans/{id}/intermediate-titles/{titleId}", plan.getId(), titleId)
                        .header("Authorization", token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/curriculum-plans/{id}/intermediate-titles", plan.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(put("/curriculum-plans/{id}/intermediate-titles/{titleId}", plan.getId(), titleId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token).content(body("X", null, 4)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownPlanReturns404() throws Exception {
        create(token("DIRECTOR"), 987654321L, body("Técnico", null, 4)).andExpect(status().isNotFound());
    }

    @Test
    void draftVersionCopiedFromAPlanCarriesItsTitlesRemappedToTheCopiedEntries() throws Exception {
        String token = token("DIRECTOR");
        create(token, plan.getId(), body("Técnico", null, 4, entries.get(0).getId(), entries.get(1).getId()))
                .andExpect(status().isCreated());

        String draft = mockMvc.perform(post("/programs/{id}/curriculum-plans", program.getId())
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"name\":\"Plan v2\",\"validFrom\":\"2028-03-01\",\"copyFromPlanId\":" + plan.getId() + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Long draftId = titleIdOf(draft);
        entityManager.flush();

        List<Long> draftEntryIds = programSubjectRepository.findByPlanIdOrderById(draftId).stream().map(ProgramSubject::getId).toList();
        mockMvc.perform(get("/curriculum-plans/{id}/intermediate-titles", draftId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Técnico"))
                .andExpect(jsonPath("$[0].subjects.length()").value(2));
        assertThat(titleRepository.findByPlanIdAndActiveTrueOrderById(draftId).get(0).getProgramSubjectIds())
                .isSubsetOf(draftEntryIds)
                .doesNotContainAnyElementsOf(entries.stream().map(ProgramSubject::getId).toList());
        assertThat(titleRepository.findByPlanIdAndActiveTrueOrderById(plan.getId())).hasSize(1);
    }

    private Long titleIdOf(String json) throws Exception {
        return new tools.jackson.databind.ObjectMapper().readTree(json).get("id").asLong();
    }
}
