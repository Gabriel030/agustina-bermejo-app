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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InformativeSessionFunnelIT extends AbstractIntegrationTest {

    private static final String PROSPECT = "/informative-sessions/{id}/registrants/{registrantId}/prospect";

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
        if (jdbc.queryForObject("select count(*) from institution", Integer.class) == 0) {
            jdbc.update("insert into institution (name) values ('Instituto de prueba')");
        }
    }

    @Test
    void aRegistrantWithoutStudentRecordBecomesAProspectWithTheInformativeSessionSourceAndRepeatingDoesNotDuplicate() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-10T18:00:00");
        long registrant = register(sessionId);
        long personId = personOf(registrant);

        assertThat(listed(preceptor, sessionId)).contains("\"isProspect\":false");
        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());
        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from student where person_id = ? and onboarding_status = 'PROSPECTO'",
                Integer.class, personId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from prospect_follow_up f join student s on s.id = f.student_id"
                + " where s.person_id = ? and f.source = 'INFORMATIVE_SESSION' and f.stage = 'NEW'", Integer.class, personId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PROSPECT_OPENED_FROM_INFORMATIVE_SESSION'"
                + " and actor_role = 'PRECEPTOR' and entity_id = (select id from student where person_id = ?)", Integer.class, personId)).isEqualTo(1);
        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].isProspect").value(true));
    }

    @Test
    void anExistingProspectKeepsItsFollowUpAndItsOriginalSource() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-11T18:00:00");
        long registrant = register(sessionId);
        long studentId = insertStudent(personOf(registrant), "PROSPECTO");
        jdbc.update("insert into prospect_follow_up (student_id, stage, source, version, created_at, updated_at)"
                + " values (?, 'CONTACTED', 'WEB', 0, now(), now())", studentId);

        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select source || '/' || stage from prospect_follow_up where student_id = ?", String.class, studentId))
                .isEqualTo("WEB/CONTACTED");
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PROSPECT_OPENED_FROM_INFORMATIVE_SESSION' and entity_id = ?",
                Integer.class, studentId)).isZero();
    }

    @Test
    void anExistingProspectWithoutFollowUpGetsOne() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-12T18:00:00");
        long registrant = register(sessionId);
        long studentId = insertStudent(personOf(registrant), "PROSPECTO");

        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select source from prospect_follow_up where student_id = ?", String.class, studentId))
                .isEqualTo("INFORMATIVE_SESSION");
        assertThat(jdbc.queryForObject("select count(*) from student where person_id = ?", Integer.class, personOf(registrant))).isEqualTo(1);
    }

    @Test
    void aConfirmedStudentPassedToTheFunnelStaysConfirmedAndIsFollowedUpAsEnrolled() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-13T18:00:00");
        long registrant = register(sessionId);
        long studentId = insertStudent(personOf(registrant), "CONFIRMADO");

        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select source || '/' || stage from prospect_follow_up where student_id = ?", String.class, studentId))
                .isEqualTo("INFORMATIVE_SESSION/ENROLLED");
        assertThat(jdbc.queryForObject("select onboarding_status from student where id = ?", String.class, studentId))
                .isEqualTo("CONFIRMADO");
        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isOk());
        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].isProspect").value(true));
    }

    @Test
    void aProspectPassedToTheFunnelStartsFollowUpAsNew() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-16T18:00:00");
        long registrant = register(sessionId);
        long studentId = insertStudent(personOf(registrant), "PROSPECTO");

        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select source || '/' || stage from prospect_follow_up where student_id = ?", String.class, studentId))
                .isEqualTo("INFORMATIVE_SESSION/NEW");
    }

    @Test
    void aCancelledSessionStillAllowsPassingARegistrantToTheFunnel() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-14T18:00:00");
        long registrant = register(sessionId);
        mockMvc.perform(post("/informative-sessions/{id}/cancel", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isOk());

        pass(preceptor, sessionId, registrant).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from prospect_follow_up f join student s on s.id = f.student_id where s.person_id = ?",
                Integer.class, personOf(registrant))).isEqualTo(1);
    }

    @Test
    void rolesWithoutManagePermissionCannotPassARegistrantToTheFunnel() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-15T18:00:00");
        long registrant = register(sessionId);

        for (String role : new String[]{"ALUMNO", "DOCENTE", "ADMINISTRATIVO", "SUBDIRECTOR"}) {
            pass(fixtures.tokenOfNewPersonWithRole(role), sessionId, registrant).andExpect(status().isForbidden());
        }
        mockMvc.perform(post(PROSPECT, sessionId, registrant)).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("select count(*) from student where person_id = ?", Integer.class, personOf(registrant))).isZero();
    }

    @Test
    void unknownSessionsAndRegistrantsOfAnotherSessionAreNotFound() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-02-16T18:00:00");
        long otherSessionId = createSession(preceptor, "2046-02-17T18:00:00");
        long registrant = register(sessionId);

        pass(preceptor, 99999999L, registrant).andExpect(status().isNotFound());
        pass(preceptor, otherSessionId, registrant).andExpect(status().isNotFound());
        pass(preceptor, sessionId, 99999999L).andExpect(status().isNotFound());
    }

    private ResultActions pass(String token, long sessionId, long registrantId) throws Exception {
        return mockMvc.perform(post(PROSPECT, sessionId, registrantId).header("Authorization", "Bearer " + token));
    }

    private String listed(String token, long sessionId) throws Exception {
        return mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private long insertStudent(long personId, String onboardingStatus) {
        jdbc.update("insert into student (institution_id, person_id, onboarding_status) select min(id), ?, ? from institution", personId, onboardingStatus);
        return jdbc.queryForObject("select id from student where person_id = ?", Long.class, personId);
    }

    private long personOf(long registrationId) {
        return jdbc.queryForObject("select person_id from informative_session_registration where id = ?", Long.class, registrationId);
    }

    private long register(long sessionId) throws Exception {
        String token = fixtures.tokenOfNewPersonWithRole("ALUMNO");
        mockMvc.perform(post("/informative-sessions/{id}/register", sessionId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        return jdbc.queryForObject("select max(id) from informative_session_registration where session_id = ?", Long.class, sessionId);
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
