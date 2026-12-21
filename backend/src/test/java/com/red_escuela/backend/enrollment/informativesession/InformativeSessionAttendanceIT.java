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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InformativeSessionAttendanceIT extends AbstractIntegrationTest {

    private static final String ATTENDANCE = "/informative-sessions/{id}/registrants/{registrantId}/attendance";
    private static final String MARK = "{\"attended\":true}";
    private static final String UNMARK = "{\"attended\":false}";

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
    void attendanceCanBeMarkedAndUnmarkedOnceTheSessionHasStartedAndTheListReflectsIt() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-01-10T18:00:00");
        long registrant = register(sessionId);
        startSession(sessionId);

        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].attended").value(false));
        setAttendance(preceptor, sessionId, registrant, MARK).andExpect(status().isNoContent());
        assertThat(attendedAt(registrant)).isNotNull();
        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].attended").value(true));

        setAttendance(preceptor, sessionId, registrant, UNMARK).andExpect(status().isNoContent());
        assertThat(attendedAt(registrant)).isNull();
        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(jsonPath("$[0].attended").value(false));
    }

    @Test
    void markingTwiceKeepsTheFirstInstant() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-01-11T18:00:00");
        long registrant = register(sessionId);
        startSession(sessionId);
        setAttendance(preceptor, sessionId, registrant, MARK).andExpect(status().isNoContent());
        jdbc.update("update informative_session_registration set attended_at = timestamp '2001-02-03 04:05:06' where id = ?", registrant);

        setAttendance(preceptor, sessionId, registrant, MARK).andExpect(status().isNoContent());

        assertThat(attendedAt(registrant)).isEqualTo("2001-02-03 04:05:06");
    }

    @Test
    void aSessionThatHasNotStartedDoesNotAdmitAttendance() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-01-12T18:00:00");
        long registrant = register(sessionId);

        setAttendance(preceptor, sessionId, registrant, MARK)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INFORMATIVE_SESSION_NOT_STARTED"));
        assertThat(attendedAt(registrant)).isNull();
    }

    @Test
    void aCancelledSessionKeepsItsListAndDoesNotAdmitAttendance() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-01-13T18:00:00");
        long registrant = register(sessionId);
        startSession(sessionId);
        mockMvc.perform(post("/informative-sessions/{id}/cancel", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isOk());

        setAttendance(preceptor, sessionId, registrant, MARK)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INFORMATIVE_SESSION_NOT_SCHEDULED"));
        mockMvc.perform(get("/informative-sessions/{id}/registrants", sessionId).header("Authorization", "Bearer " + preceptor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(registrant))
                .andExpect(jsonPath("$[0].attended").value(false));
        assertThat(attendedAt(registrant)).isNull();
    }

    @Test
    void rolesWithoutManagePermissionCannotChangeAttendance() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-01-14T18:00:00");
        long registrant = register(sessionId);
        startSession(sessionId);

        for (String role : new String[]{"ALUMNO", "DOCENTE", "ADMINISTRATIVO", "SUBDIRECTOR"}) {
            setAttendance(fixtures.tokenOfNewPersonWithRole(role), sessionId, registrant, MARK).andExpect(status().isForbidden());
        }
        mockMvc.perform(put(ATTENDANCE, sessionId, registrant).contentType(MediaType.APPLICATION_JSON).content(MARK))
                .andExpect(status().isUnauthorized());
        assertThat(attendedAt(registrant)).isNull();
    }

    @Test
    void unknownSessionsRegistrantsOfAnotherSessionAndMissingFlagAreRejected() throws Exception {
        String preceptor = fixtures.tokenOfNewPersonWithRole("PRECEPTOR");
        long sessionId = createSession(preceptor, "2046-01-15T18:00:00");
        long otherSessionId = createSession(preceptor, "2046-01-16T18:00:00");
        long registrant = register(sessionId);
        startSession(sessionId);
        startSession(otherSessionId);

        setAttendance(preceptor, 99999999L, registrant, MARK).andExpect(status().isNotFound());
        setAttendance(preceptor, otherSessionId, registrant, MARK).andExpect(status().isNotFound());
        setAttendance(preceptor, sessionId, 99999999L, MARK).andExpect(status().isNotFound());
        setAttendance(preceptor, sessionId, registrant, "{}").andExpect(status().isBadRequest());
    }

    private ResultActions setAttendance(String token, long sessionId, long registrantId, String body) throws Exception {
        return mockMvc.perform(put(ATTENDANCE, sessionId, registrantId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String attendedAt(long registrationId) {
        return jdbc.queryForObject("select to_char(attended_at, 'YYYY-MM-DD HH24:MI:SS') from informative_session_registration where id = ?",
                String.class, registrationId);
    }

    private void startSession(long sessionId) {
        jdbc.update("update informative_session set scheduled_at = timestamp '2000-01-01 10:00:00' where id = ?", sessionId);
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
