package com.red_escuela.backend.enrollment.informativesession;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.dto.RegisterRequest;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class SelfServiceSignUpJourneyIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aSelfRegisteredVisitorSeesTheSessionAndReservesAPlace() throws Exception {
        String preceptor = new InformativeSessionFixtures(transactionTemplate, entityManager, roleRepository, jwtService)
                .tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor);
        String visitor = signUp("journey.visitor");
        markEmailAsVerified("journey.visitor");

        mockMvc.perform(get("/informative-sessions").header("Authorization", "Bearer " + visitor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + sessionId + ")].registeredByMe").value(false))
                .andExpect(jsonPath("$[?(@.id==" + sessionId + ")].registrationCount").value(0));

        mockMvc.perform(post("/informative-sessions/{id}/register", sessionId).header("Authorization", "Bearer " + visitor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registeredByMe").value(true))
                .andExpect(jsonPath("$.registrationCount").value(1));

        assertThat(jdbc.queryForObject("select count(*) from informative_session_registration where session_id = ?",
                Integer.class, sessionId)).isEqualTo(1);
        mockMvc.perform(post("/informative-sessions/{id}/register", sessionId).header("Authorization", "Bearer " + visitor))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_REGISTERED_FOR_INFORMATIVE_SESSION"));
    }

    @Test
    void anUnverifiedVisitorCannotReserveUntilTheEmailIsVerified() throws Exception {
        String preceptor = new InformativeSessionFixtures(transactionTemplate, entityManager, roleRepository, jwtService)
                .tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor);
        String visitor = signUp("journey.unverified");

        mockMvc.perform(post("/informative-sessions/{id}/register", sessionId).header("Authorization", "Bearer " + visitor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
        assertThat(jdbc.queryForObject("select count(*) from informative_session_registration where session_id = ?",
                Integer.class, sessionId)).isZero();

        markEmailAsVerified("journey.unverified");
        mockMvc.perform(post("/informative-sessions/{id}/register", sessionId).header("Authorization", "Bearer " + visitor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registeredByMe").value(true));
    }

    @Test
    void anUnverifiedVisitorCannotRequestAProgram() throws Exception {
        String visitor = signUp("journey.noprogram");

        mockMvc.perform(post("/me/program-enrollment-applications").param("programId", "1").param("cohortId", "1")
                        .header("Authorization", "Bearer " + visitor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    }

    @Test
    void registrationSendsAVerificationLinkAndTheVisitorCanAskForAnotherOne() throws Exception {
        String visitor = signUp("journey.resend");

        assertThat(verificationTokenCount("journey.resend")).isEqualTo(1);
        mockMvc.perform(post("/me/email-verification/resend").header("Authorization", "Bearer " + visitor))
                .andExpect(status().isNoContent());
        assertThat(verificationTokenCount("journey.resend")).isEqualTo(1);
    }

    @Test
    void aSelfRegisteredVisitorCannotManageSessions() throws Exception {
        String visitor = signUp("journey.noadmin");

        mockMvc.perform(post("/informative-sessions").header("Authorization", "Bearer " + visitor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Charla\",\"scheduledAt\":\"2045-03-10T18:00:00\",\"modality\":\"ONLINE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void theVisitorHasNoRolesUntilStaffGrantsThem() throws Exception {
        String visitor = signUp("journey.noroles");

        mockMvc.perform(get("/me").header("Authorization", "Bearer " + visitor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").isEmpty());
    }

    private void markEmailAsVerified(String username) {
        jdbc.update("update person set email_verified = true where username = ?", username);
    }

    private Integer verificationTokenCount(String username) {
        return jdbc.queryForObject("select count(*) from email_verification_token t join person p on p.id = t.person_id where p.username = ?",
                Integer.class, username);
    }

    private String signUp(String suffix) throws Exception {
        Long institutionId = transactionTemplate.execute(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto " + suffix);
            entityManager.persist(institution);
            entityManager.flush();
            return institution.getId();
        });
        RegisterRequest request = new RegisterRequest("Sofía", "Ramírez", suffix + "@example.com", suffix, "Test1234",
                institutionId, true, true, LocalDate.of(2000, 1, 15), null, null, null, null, true, null);
        String response = mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asString("");
    }

    private long createSession(String token) throws Exception {
        String response = mockMvc.perform(post("/informative-sessions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Charla de bienvenida\",\"scheduledAt\":\"2045-03-10T18:00:00\",\"modality\":\"ONLINE\","
                                + "\"meetingUrl\":\"https://meet.example.com/charla\",\"capacity\":5}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }
}
