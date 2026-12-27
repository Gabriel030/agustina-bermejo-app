package com.red_escuela.backend.platform.controller;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.specialist.InstanceHealthKeeper;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformInstanceHealthIT extends AbstractIntegrationTest {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock clock;

    @Autowired
    private InstanceHealthKeeper healthKeeper;

    private String adminToken;
    private String directorToken;

    @BeforeEach
    void createUsers() {
        adminToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("PLATFORM_ADMIN", "Paula", "Plataforma")));
        directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DIRECTOR", "Diego", "Director")));
    }

    @AfterEach
    void clearRegistry() {
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void healthyHeartbeatStoresOkOnceAndRepeatedHeartbeatsAddNoEvent() throws Exception {
        String credential = register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        heartbeat(credential, bodyWithMetrics(now.minusMinutes(2), 0));
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(1), 0));

        assertThat(stateOf(instituteId)).isEqualTo("OK");
        assertThat(eventCount(instituteId)).isEqualTo(1);
    }

    @Test
    void heartbeatWithDeadLettersTurnsTheInstanceCriticalAndRecordsTheTransition() throws Exception {
        String credential = register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        heartbeat(credential, bodyWithMetrics(now.minusMinutes(2), 0));
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(1), 2));

        assertThat(stateOf(instituteId)).isEqualTo("CRITICAL");
        List<String> transitions = jdbc.queryForList("select coalesce(from_state, 'NONE') || '>' || to_state from platform_instance_health_event where institute_id = ? order by id", String.class, instituteId);
        assertThat(transitions).containsExactly("NONE>OK", "OK>CRITICAL");
    }

    @Test
    void silenceBeyondFifteenMinutesTurnsTheInstanceOfflineOnceAndNeverReportedStaysNever() throws Exception {
        String credential = register("Instituto Norte");
        register("Instituto Sur", "https://sur.example.org");
        Long instituteId = instituteId("Instituto Norte");
        Long neverId = instituteId("Instituto Sur");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(1), 0));
        jdbc.update("update platform_institute set last_seen_at = ? where id = ?", now.minusMinutes(20), instituteId);

        healthKeeper.reassessAll();
        healthKeeper.reassessAll();

        assertThat(stateOf(instituteId)).isEqualTo("OFFLINE");
        assertThat(stateOf(neverId)).isEqualTo("NEVER");
        assertThat(eventCount(instituteId)).isEqualTo(2);
        assertThat(eventCount(neverId)).isEqualTo(1);
    }

    @Test
    void healthEndpointReturnsStateReasonsEventsAndAvailability() throws Exception {
        String credential = register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(1), 3));
        jdbc.update("update platform_instance_health_event set at = ? where institute_id = ?", now.minusHours(2), instituteId);

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/health").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CRITICAL"))
                .andExpect(jsonPath("$.since").isNotEmpty())
                .andExpect(jsonPath("$.evaluatedAt").isNotEmpty())
                .andExpect(jsonPath("$.reasons[0]").value("3 eventos en dead-letter"))
                .andExpect(jsonPath("$.areas.length()").value(4))
                .andExpect(jsonPath("$.areas[?(@.area=='APPLICATION')].state").value("CRITICAL"))
                .andExpect(jsonPath("$.areas[?(@.area=='APPLICATION')].reasons[0]").value("3 eventos en dead-letter"))
                .andExpect(jsonPath("$.areas[?(@.area=='HOST')].state").value("OK"))
                .andExpect(jsonPath("$.areas[?(@.area=='DATABASE')].state").value("OK"))
                .andExpect(jsonPath("$.areas[?(@.area=='BACKUP')].state").value("OK"))
                .andExpect(jsonPath("$.lastReport.report.http.total").value(100))
                .andExpect(jsonPath("$.recentEvents[0].toState").value("CRITICAL"))
                .andExpect(jsonPath("$.recentEvents[0].fromState").value((Object) null))
                .andExpect(jsonPath("$.availability7dPercent").value(100.0))
                .andExpect(jsonPath("$.availability30dPercent").value(100.0));
    }

    @Test
    void healthEndpointOfAnInstituteThatNeverReportedHasNeverStateAndNoAvailability() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/health").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("NEVER"))
                .andExpect(jsonPath("$.reasons").isEmpty())
                .andExpect(jsonPath("$.areas").isEmpty())
                .andExpect(jsonPath("$.lastReport.report").value((Object) null))
                .andExpect(jsonPath("$.recentEvents").isEmpty())
                .andExpect(jsonPath("$.availability7dPercent").value((Object) null));
    }

    @Test
    void healthEndpointOfAnUnknownInstituteIsNotFound() throws Exception {
        mockMvc.perform(get("/platform/institutes/999999/health").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void overviewCountsEveryStateOfTheEnvironmentAndListsOnlyInstancesNeedingAttention() throws Exception {
        String healthy = register("Instituto Norte");
        String broken = register("Instituto Sur", "https://sur.example.org");
        register("Instituto Este", "https://este.example.org");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        heartbeat(healthy, bodyWithMetrics(now.minusMinutes(1), 0));
        heartbeat(broken, bodyWithMetrics(now.minusMinutes(1), 1));
        healthKeeper.reassessAll();

        mockMvc.perform(get("/platform/overview?environment=PROD").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.environment").value("PROD"))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.counts.OK").value(1))
                .andExpect(jsonPath("$.counts.CRITICAL").value(1))
                .andExpect(jsonPath("$.counts.NEVER").value(1))
                .andExpect(jsonPath("$.counts.OFFLINE").value(0))
                .andExpect(jsonPath("$.attention.length()").value(1))
                .andExpect(jsonPath("$.attention[0].name").value("Instituto Sur"))
                .andExpect(jsonPath("$.attention[0].health.state").value("CRITICAL"))
                .andExpect(jsonPath("$.attention[0].health.reasons[0]").value("1 eventos en dead-letter"))
                .andExpect(jsonPath("$.attention[0].lastReportAt").isNotEmpty());
    }

    @Test
    void overviewDefaultsToProductionAndIgnoresDevInstances() throws Exception {
        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Dev\",\"webAddress\":\"https://dev.example.org\",\"environment\":\"DEV\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/platform/overview").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.environment").value("PROD"))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void institutesListCarriesTheHealthAndTheLastReportTime() throws Exception {
        String credential = register("Instituto Norte");
        register("Instituto Sur", "https://sur.example.org");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(1), 0));

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Instituto Norte"))
                .andExpect(jsonPath("$[0].health.state").value("OK"))
                .andExpect(jsonPath("$[0].health.reasons").isEmpty())
                .andExpect(jsonPath("$[0].lastReportAt").value(now.minusMinutes(1).toString()))
                .andExpect(jsonPath("$[1].name").value("Instituto Sur"))
                .andExpect(jsonPath("$[1].health.state").value("NEVER"))
                .andExpect(jsonPath("$[1].lastReportAt").value((Object) null));
    }

    @Test
    void healthEndpointsAreForbiddenForTheDirectorAndUnauthorizedWithoutSession() throws Exception {
        mockMvc.perform(get("/platform/overview").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/1/health").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/overview")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/platform/institutes/1/health")).andExpect(status().isUnauthorized());
    }

    private String stateOf(Long instituteId) {
        return jdbc.queryForObject("select state from platform_instance_health where institute_id = ?", String.class, instituteId);
    }

    private int eventCount(Long instituteId) {
        return jdbc.queryForObject("select count(*) from platform_instance_health_event where institute_id = ?", Integer.class, instituteId);
    }

    private String bodyWithMetrics(LocalDateTime sampledAt, int deadLetters) {
        return """
                {"appVersion":"2026.12.1","intervalSeconds":60,"modules":[],"metrics":{"sampledAt":"%s","windowSeconds":60,"partial":false,
                "host":{"cpuPercent":20.0,"load1":0.7,"memTotalBytes":17179869184,"memAvailableBytes":9663676416,"diskTotalBytes":512110190592,"diskFreeBytes":301989888000,"uptimeSeconds":1209600},
                "jvm":{"heapUsedBytes":402653184,"heapMaxBytes":805306368,"processCpuPercent":4.1,"uptimeSeconds":86400},
                "http":{"total":100,"status2xx":100,"status3xx":0,"status4xx":0,"status5xx":0,"topRoutes":[],"topErrorCodes":[]},
                "database":{"poolActive":3,"poolMax":20,"poolPending":0,"sizeBytes":734003200,"connections":9,"maxConnections":100,"longestQueryMs":120,
                  "backup":{"lastSuccessAt":"%s","lastRunOk":true},"lastMigration":635},
                "app":{"outboxOldestSeconds":0,"deadLetters":%d,"jobsStale":0,"jobsStaleCritical":0,"jobsFailing":0,"circuitsOpen":0}}}
                """.formatted(sampledAt, sampledAt.minusHours(1), deadLetters);
    }

    private String register(String name) throws Exception {
        return register(name, "https://norte.example.org");
    }

    private String register(String name, String webAddress) throws Exception {
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"webAddress\":\"" + webAddress + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.credential");
    }

    private void heartbeat(String credential, String body) throws Exception {
        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    private Long instituteId(String name) {
        return jdbc.queryForObject("select id from platform_institute where name = ?", Long.class, name);
    }

    private Person persistPerson(String roleName, String name, String lastname) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName(name);
        person.setLastname(lastname);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
