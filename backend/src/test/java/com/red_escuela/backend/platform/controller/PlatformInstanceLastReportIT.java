package com.red_escuela.backend.platform.controller;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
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
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformInstanceLastReportIT extends AbstractIntegrationTest {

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

    private String adminToken;
    private String directorToken;

    @BeforeEach
    void createUsers() {
        adminToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("PLATFORM_ADMIN", "Paula", "Plataforma")));
        directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DIRECTOR", "Diego", "Director")));
    }

    @AfterEach
    void clearRegistry() {
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void lastReportReturnsTheNewestSampleAndTheSummaryOfTheLastHourOnly() throws Exception {
        String credential = register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        heartbeat(credential, bodyWithMetrics(now.minusHours(3), 100, 10, 1, 90.0));
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(30), 200, 20, 2, 40.5));
        heartbeat(credential, bodyWithMetrics(now.minusMinutes(5), 300, 30, 3, 55.25));

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/last-report").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report.sampledAt").value(now.minusMinutes(5).toString()))
                .andExpect(jsonPath("$.report.receivedAt").isNotEmpty())
                .andExpect(jsonPath("$.report.intervalSeconds").value(60))
                .andExpect(jsonPath("$.report.windowSeconds").value(60))
                .andExpect(jsonPath("$.report.partial").value(false))
                .andExpect(jsonPath("$.report.appVersion").value("2026.12.1"))
                .andExpect(jsonPath("$.report.host.cpuPercent").value(55.25))
                .andExpect(jsonPath("$.report.host.memTotalBytes").value(17179869184L))
                .andExpect(jsonPath("$.report.jvm.heapUsedBytes").value(402653184))
                .andExpect(jsonPath("$.report.http.total").value(300))
                .andExpect(jsonPath("$.report.http.status4xx").value(30))
                .andExpect(jsonPath("$.report.http.status5xx").value(3))
                .andExpect(jsonPath("$.report.http.p50Ms").doesNotExist())
                .andExpect(jsonPath("$.report.http.p95Ms").doesNotExist())
                .andExpect(jsonPath("$.report.http.p99Ms").doesNotExist())
                .andExpect(jsonPath("$.report.http.topRoutes[0].route").value("/students/{id}"))
                .andExpect(jsonPath("$.report.database.poolMax").value(20))
                .andExpect(jsonPath("$.report.database.backup.lastRunOk").value(true))
                .andExpect(jsonPath("$.report.database.lastMigration").value(635))
                .andExpect(jsonPath("$.report.app.jobsFailing").value(1))
                .andExpect(jsonPath("$.lastHour.samples").value(2))
                .andExpect(jsonPath("$.lastHour.requestsTotal").value(500))
                .andExpect(jsonPath("$.lastHour.requests4xx").value(50))
                .andExpect(jsonPath("$.lastHour.requests5xx").value(5))
                .andExpect(jsonPath("$.lastHour.maxHostCpuPercent").value(55.25))
                .andExpect(jsonPath("$.lastHour.maxHeapUsedPercent").value(50.0));
    }

    @Test
    void lastReportOfAnInstituteThatNeverReportedIsOkWithNullReport() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/last-report").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report").value((Object) null))
                .andExpect(jsonPath("$.lastHour").value((Object) null));
    }

    @Test
    void lastReportOfAnUnknownInstituteIsNotFound() throws Exception {
        mockMvc.perform(get("/platform/institutes/999999/last-report").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void lastReportIsForbiddenForTheDirectorAndUnauthorizedWithoutSession() throws Exception {
        mockMvc.perform(get("/platform/institutes/1/last-report").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/1/last-report")).andExpect(status().isUnauthorized());
    }

    private String bodyWithMetrics(LocalDateTime sampledAt, int total, int errors4xx, int errors5xx, double cpuPercent) {
        return """
                {"appVersion":"2026.12.1","intervalSeconds":60,"modules":[],"metrics":{"sampledAt":"%s","windowSeconds":60,"partial":false,
                "host":{"cpuPercent":%s,"load1":0.7,"memTotalBytes":17179869184,"memAvailableBytes":9663676416,"diskTotalBytes":512110190592,"diskFreeBytes":301989888000,"uptimeSeconds":1209600},
                "jvm":{"heapUsedBytes":402653184,"heapMaxBytes":805306368,"processCpuPercent":4.1,"uptimeSeconds":86400},
                "http":{"total":%d,"status2xx":%d,"status3xx":0,"status4xx":%d,"status5xx":%d,
                  "topRoutes":[{"method":"GET","route":"/students/{id}","count":96,"errors4xx":3,"errors5xx":0}],"topErrorCodes":[]},
                "database":{"poolActive":3,"poolMax":20,"poolPending":0,"sizeBytes":734003200,"connections":9,"maxConnections":100,"longestQueryMs":120,
                  "backup":{"lastSuccessAt":"2026-12-21T03:12:00","lastRunOk":true},"lastMigration":635},
                "app":{"outboxOldestSeconds":0,"deadLetters":0,"jobsStale":0,"jobsStaleCritical":0,"jobsFailing":1,"circuitsOpen":0}}}
                """.formatted(sampledAt, cpuPercent, total, total - errors4xx - errors5xx, errors4xx, errors5xx);
    }

    private String register(String name) throws Exception {
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"webAddress\":\"https://norte.example.org\"}"))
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
