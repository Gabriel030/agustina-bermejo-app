package com.red_escuela.backend.enrollment.informativesession;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InformativeSessionRegistrantEmailResendIT extends AbstractIntegrationTest {

    private static final String RESEND = "/informative-sessions/{id}/registrants/{registrantId}/email-verification/resend";

    @Autowired
    private MockMvc mockMvc;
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
    private InformativeSessionFixtures fixtures;

    @BeforeEach
    void createFixtures() {
        fixtures = new InformativeSessionFixtures(transactionTemplate, entityManager, roleRepository, jwtService);
    }

    @Test
    void directorAndPreceptorResendTheLinkOfAnUnverifiedRegistrantAndTheActorIsAudited() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        String director = fixtures.tokenOfNewPersonWithRole("DIRECTOR");
        long sessionId = createSession(preceptor, "2045-08-10T18:00:00");
        long first = registerUnverified(sessionId);
        long second = registerUnverified(sessionId);

        mockMvc.perform(post(RESEND, sessionId, first).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isNoContent());
        mockMvc.perform(post(RESEND, sessionId, second).header("Authorization", "Bearer " + director))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'EMAIL_VERIFICATION_RESENT_BY_STAFF'"
                + " and entity_type = 'PERSON' and entity_id = ? and actor_person_id is not null and actor_role = 'PRECEPTOR'",
                Integer.class, personOf(first))).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'EMAIL_VERIFICATION_RESENT_BY_STAFF'"
                + " and entity_id = ? and actor_role = 'DIRECTOR'", Integer.class, personOf(second))).isEqualTo(1);
    }

    @Test
    void rolesWithoutManagePermissionCannotResend() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2045-08-11T18:00:00");
        long registrant = registerUnverified(sessionId);

        for (String role : new String[]{"ALUMNO", "DOCENTE", "ADMINISTRATIVO", "SUBDIRECTOR"}) {
            mockMvc.perform(post(RESEND, sessionId, registrant).header("Authorization", "Bearer " + fixtures.tokenOfNewPersonWithRole(role)))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(post(RESEND, sessionId, registrant)).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'EMAIL_VERIFICATION_RESENT_BY_STAFF' and entity_id = ?",
                Integer.class, personOf(registrant))).isZero();
    }

    @Test
    void aSecondResendWithinTenMinutesIsRejectedWithTheNextAllowedInstantAndTheListShowsIt() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2045-08-12T18:00:00");
        long registrant = registerUnverified(sessionId);
        mockMvc.perform(post(RESEND, sessionId, registrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isNoContent());

        mockMvc.perform(post(RESEND, sessionId, registrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("REGISTRANT_EMAIL_RESEND_TOO_SOON"))
                .andExpect(jsonPath("$.details.nextResendAt").exists());
        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(registrant))
                .andExpect(jsonPath("$[0].emailVerified").value(false))
                .andExpect(jsonPath("$[0].nextResendAt").exists());
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'EMAIL_VERIFICATION_RESENT_BY_STAFF' and entity_id = ?",
                Integer.class, personOf(registrant))).isEqualTo(1);
    }

    @Test
    void theResendIsAllowedAgainOnceTenMinutesHavePassedAndTheListNoLongerShowsTheWait() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2045-08-13T18:00:00");
        long registrant = registerUnverified(sessionId);
        mockMvc.perform(post(RESEND, sessionId, registrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isNoContent());
        jdbc.update("update audit_log set occurred_at = occurred_at - interval '11 minutes' where action = 'EMAIL_VERIFICATION_RESENT_BY_STAFF' and entity_id = ?",
                personOf(registrant));

        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].nextResendAt").doesNotExist());
        mockMvc.perform(post(RESEND, sessionId, registrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'EMAIL_VERIFICATION_RESENT_BY_STAFF' and entity_id = ?",
                Integer.class, personOf(registrant))).isEqualTo(2);
    }

    @Test
    void theWaitIsPerRegistrantAndNotPerSession() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2045-08-14T18:00:00");
        long first = registerUnverified(sessionId);
        long second = registerUnverified(sessionId);

        mockMvc.perform(post(RESEND, sessionId, first).header("Authorization", "Bearer " + preceptor)).andExpect(status().isNoContent());
        mockMvc.perform(post(RESEND, sessionId, second).header("Authorization", "Bearer " + preceptor)).andExpect(status().isNoContent());
    }

    @Test
    void aVerifiedRegistrantIsReportedAsVerifiedWithoutWaitAndCannotBeResent() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2045-08-15T18:00:00");
        long registrant = registerUnverified(sessionId);
        jdbc.update("update person set email_verified = true where id = ?", personOf(registrant));

        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].emailVerified").value(true))
                .andExpect(jsonPath("$[0].nextResendAt").doesNotExist());
        mockMvc.perform(post(RESEND, sessionId, registrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REGISTRANT_EMAIL_ALREADY_VERIFIED"));
    }

    @Test
    void unknownSessionsAndRegistrantsOfAnotherSessionAreNotFound() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2045-08-16T18:00:00");
        long otherSessionId = createSession(preceptor, "2045-08-17T18:00:00");
        long registrant = registerUnverified(sessionId);

        mockMvc.perform(post(RESEND, 99999999L, registrant).header("Authorization", "Bearer " + preceptor)).andExpect(status().isNotFound());
        mockMvc.perform(post(RESEND, otherSessionId, registrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(RESEND, sessionId, 99999999L).header("Authorization", "Bearer " + preceptor)).andExpect(status().isNotFound());
    }

    @Test
    void cancelledAndAlreadyStartedSessionsDoNotAllowTheResend() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long cancelled = createSession(preceptor, "2045-08-18T18:00:00");
        long cancelledRegistrant = registerUnverified(cancelled);
        mockMvc.perform(post("/informative-sessions/{id}/cancel", cancelled).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isOk());
        long started = createSession(preceptor, "2045-08-19T18:00:00");
        long startedRegistrant = registerUnverified(started);
        jdbc.update("update informative_session set scheduled_at = timestamp '2000-01-01 10:00:00' where id = ?", started);

        mockMvc.perform(post(RESEND, cancelled, cancelledRegistrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INFORMATIVE_SESSION_NOT_SCHEDULED"));
        mockMvc.perform(post(RESEND, started, startedRegistrant).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INFORMATIVE_SESSION_ALREADY_STARTED"));
    }

    private long registerUnverified(long sessionId) throws Exception {
        String token = fixtures.tokenOfNewPersonWithRole("ALUMNO");
        mockMvc.perform(post("/informative-sessions/{id}/register", sessionId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        long registrationId = jdbc.queryForObject("select max(id) from informative_session_registration where session_id = ?", Long.class, sessionId);
        long personId = personOf(registrationId);
        jdbc.update("update person set email_verified = false where id = ?", personId);
        if (jdbc.queryForObject("select count(*) from institution", Integer.class) == 0) {
            jdbc.update("insert into institution (name) values ('Instituto de prueba')");
        }
        jdbc.update("insert into student (institution_id, person_id, onboarding_status) select min(id), ?, 'CONFIRMADO' from institution", personId);
        return registrationId;
    }

    private long personOf(long registrationId) {
        return jdbc.queryForObject("select person_id from informative_session_registration where id = ?", Long.class, registrationId);
    }

    private long createSession(String token, String scheduledAt) throws Exception {
        String response = mockMvc.perform(post("/informative-sessions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Charla informativa\",\"scheduledAt\":\"" + scheduledAt + "\",\"modality\":\"ONLINE\","
                                + "\"meetingUrl\":\"https://meet.example.com/charla\",\"capacity\":10}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(response.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }
}
