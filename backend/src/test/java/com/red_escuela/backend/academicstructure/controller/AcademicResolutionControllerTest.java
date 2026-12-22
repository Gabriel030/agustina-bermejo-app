package com.red_escuela.backend.academicstructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AcademicResolutionControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private CurriculumPlanRepository curriculumPlanRepository;

    private String tokenWithRole(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("resolution-" + roleName.toLowerCase() + "-" + System.nanoTime());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private Program persistProgram() {
        Program program = new Program();
        program.setName("Carrera " + System.nanoTime());
        program.setStatus(StatusType.ACTIVE);
        program.setTotalYears(3);
        entityManager.persist(program);
        entityManager.flush();
        return program;
    }

    private static String body(String number, String issuer) {
        return "{\"number\":\"" + number + "\",\"issuer\":\"" + issuer + "\",\"issuedOn\":\"2024-12-12\","
                + "\"effectiveFrom\":\"2025-03-01\",\"transitionClause\":\"Quienes ya cursan terminan por el diseño anterior\"}";
    }

    private long createResolution(String token, String number) throws Exception {
        String response = mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(body(number, "DGCyE")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void administrativeStaffCreatesAResolutionThatStartsWithoutPlans() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");

        mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(body("5308/24", "DGCyE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("5308/24"))
                .andExpect(jsonPath("$.dataPending").value(false))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.plans").isEmpty())
                .andExpect(jsonPath("$.transitionClause").value("Quienes ya cursan terminan por el diseño anterior"));
    }

    @Test
    void aSecondResolutionWithTheSameIssuerAndNumberIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        createResolution(token, "854/16");

        mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(body("854/16", "DGCyE")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACADEMIC_RESOLUTION_NUMBER_TAKEN"));
    }

    @Test
    void aTeacherCannotReadOrWriteResolutions() throws Exception {
        String token = tokenWithRole("DOCENTE");

        mockMvc.perform(get("/academic-resolutions").header("Authorization", token)).andExpect(status().isForbidden());
        mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(body("1/25", "DGCyE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void updatingAResolutionChangesItsDataAndKeepsItsId() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        long id = createResolution(token, "1369/25");

        mockMvc.perform(put("/academic-resolutions/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(body("1369/25-R", "DGCyE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.number").value("1369/25-R"));
    }

    @Test
    void aResolutionCannotSupersedeOrRectifyItself() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        long id = createResolution(token, "2/25");

        mockMvc.perform(put("/academic-resolutions/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token)
                        .content("{\"number\":\"2/25\",\"issuer\":\"DGCyE\",\"issuedOn\":\"2025-01-01\","
                                + "\"effectiveFrom\":\"2025-03-01\",\"rectifiesResolutionId\":" + id + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACADEMIC_RESOLUTION_SELF_REFERENCE"));
    }

    @Test
    void aReferencedResolutionThatDoesNotExistIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");

        mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token)
                        .content("{\"number\":\"3/25\",\"issuer\":\"DGCyE\",\"issuedOn\":\"2025-01-01\","
                                + "\"effectiveFrom\":\"2025-03-01\",\"supersedesResolutionId\":999999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACADEMIC_RESOLUTION_REFERENCE_NOT_FOUND"));
    }

    @Test
    void readingAResolutionThatDoesNotExistReturns404() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");

        mockMvc.perform(get("/academic-resolutions/{id}", 999999).header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void aPlanCannotBeCreatedWithAResolutionThatDoesNotExist() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Program program = persistProgram();

        mockMvc.perform(post("/programs/{id}/curriculum-plans", program.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token)
                        .content("{\"name\":\"Plan\",\"validFrom\":\"2026-03-01\",\"resolutionId\":999999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACADEMIC_RESOLUTION_REFERENCE_NOT_FOUND"));
    }

    @Test
    void aDraftPlanCreatedWithAResolutionAppearsUnderItAndTheResolutionIsDraftUntilActivated() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Program program = persistProgram();
        long resolutionId = createResolution(token, "4/25");

        mockMvc.perform(post("/programs/{id}/curriculum-plans", program.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token)
                        .content("{\"name\":\"Plan nuevo\",\"validFrom\":\"2026-03-01\",\"resolutionId\":" + resolutionId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resolution.id").value(resolutionId))
                .andExpect(jsonPath("$.resolution.number").value("4/25"));

        mockMvc.perform(get("/academic-resolutions/{id}", resolutionId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.plans.length()").value(1))
                .andExpect(jsonPath("$.plans[0].programId").value(program.getId()))
                .andExpect(jsonPath("$.plans[0].status").value("DRAFT"));
    }

    @Test
    void aDraftPlanCreatedWithoutAResolutionGetsAPendingOne() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Program program = persistProgram();

        mockMvc.perform(post("/programs/{id}/curriculum-plans", program.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token)
                        .content("{\"name\":\"Plan sin resolución\",\"validFrom\":\"2026-03-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resolution.dataPending").value(true))
                .andExpect(jsonPath("$.resolution.issuer").value("SIN DATOS"));
    }

    @Test
    void assigningAResolutionToAnExistingPlanReplacesThePendingOne() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Program program = persistProgram();
        long resolutionId = createResolution(token, "5/25");
        String created = mockMvc.perform(post("/programs/{id}/curriculum-plans", program.getId())
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", token)
                        .content("{\"name\":\"Plan\",\"validFrom\":\"2026-03-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long planId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(put("/curriculum-plans/{id}", planId).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"resolutionId\":" + resolutionId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution.id").value(resolutionId));

        CurriculumPlan plan = curriculumPlanRepository.findById(planId).orElseThrow();
        assertThat(plan.getResolution().getId()).isEqualTo(resolutionId);
        assertThat(plan.getValidFrom()).isEqualTo(LocalDate.of(2026, 3, 1));
    }

@Test
void creatingAResolutionWhoseEffectiveDateIsBeforeItsIssueDateIsRejected() throws Exception {
    String token = tokenWithRole("ADMINISTRATIVO");

    mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", token)
                    .content("{\"number\":\"7/26\",\"issuer\":\"DGCyE\",\"issuedOn\":\"2026-12-10\","
                            + "\"effectiveFrom\":\"2026-12-09\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACADEMIC_RESOLUTION_EFFECTIVE_BEFORE_ISSUE"));
}

@Test
void creatingAResolutionWhoseEffectiveDateEqualsItsIssueDateIsAccepted() throws Exception {
    String token = tokenWithRole("ADMINISTRATIVO");

    mockMvc.perform(post("/academic-resolutions").contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", token)
                    .content("{\"number\":\"8/26\",\"issuer\":\"DGCyE\",\"issuedOn\":\"2026-12-10\","
                            + "\"effectiveFrom\":\"2026-12-10\"}"))
            .andExpect(status().isCreated());
}

@Test
void updatingAResolutionSoItsEffectiveDateFallsBeforeItsIssueDateIsRejectedAndKeepsTheStoredDates() throws Exception {
    String token = tokenWithRole("ADMINISTRATIVO");
    long id = createResolution(token, "9/26");

    mockMvc.perform(put("/academic-resolutions/{id}", id).contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", token)
                    .content("{\"number\":\"9/26\",\"issuer\":\"DGCyE\",\"issuedOn\":\"2026-12-10\","
                            + "\"effectiveFrom\":\"2026-01-01\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACADEMIC_RESOLUTION_EFFECTIVE_BEFORE_ISSUE"));
    mockMvc.perform(get("/academic-resolutions/{id}", id).header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.effectiveFrom").value(org.hamcrest.Matchers.not("2026-01-01")));
}
}
