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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformInstanceMetricsIT extends AbstractIntegrationTest {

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
        jdbc.update("delete from platform_instance_sample_hourly");
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void givenRawSamples_whenRequestsAreAskedPerFiveMinutes_thenTheyAreSummedPerBucketAndEmptyBucketsAreNull() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime from = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusHours(1);
        insertSample(instituteId, from.plusMinutes(1), 10, 1, 0, 20.0, null);
        insertSample(instituteId, from.plusMinutes(3), 5, 0, 2, 40.0, null);
        insertSample(instituteId, from.plusMinutes(12), 7, 3, 0, 60.0, null);

        mockMvc.perform(metrics(instituteId, "requests", from, from.plusMinutes(15), 300))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metric").value("requests"))
                .andExpect(jsonPath("$.unit").value("COUNT"))
                .andExpect(jsonPath("$.stepSeconds").value(300))
                .andExpect(jsonPath("$.summarizedByHour").value(true))
                .andExpect(jsonPath("$.points.length()").value(3))
                .andExpect(jsonPath("$.points[0].at").value(ISO_LOCAL_DATE_TIME.format(from)))
                .andExpect(jsonPath("$.points[0].value").value(15))
                .andExpect(jsonPath("$.points[1].value").value((Object) null))
                .andExpect(jsonPath("$.points[2].value").value(7));
    }

    @Test
    void givenRawSamples_whenCpuAndMemoryAreAsked_thenPercentagePointsAreReturned() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime from = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusHours(1);
        insertSample(instituteId, from.plusMinutes(1), 10, 0, 0, 20.0, null);
        insertSample(instituteId, from.plusMinutes(2), 10, 0, 0, 40.0, null);

        mockMvc.perform(metrics(instituteId, "hostCpu", from, from.plusMinutes(5), 300))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unit").value("PERCENT"))
                .andExpect(jsonPath("$.points[0].value").value(30.0));
        mockMvc.perform(metrics(instituteId, "hostMemory", from, from.plusMinutes(5), 300))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points[0].value").value(25.0));
        mockMvc.perform(metrics(instituteId, "heap", from, from.plusMinutes(5), 300))
                .andExpect(jsonPath("$.points[0].value").value(50.0));
    }

    @Test
    void givenAnOlderRange_whenRequestsAreAsked_thenTheHourlySummaryIsUsed() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime tenDaysAgo = now.minusDays(10);
        insertHourly(instituteId, tenDaysAgo, 60, 600, 600L * 1024 * 1024 * 1024, 20.0);
        insertHourly(instituteId, tenDaysAgo.plusHours(1), 60, 900, 600L * 1024 * 1024 * 1024, 30.0);
        insertSample(instituteId, now.minusMinutes(5), 11, 0, 0, 50.0, null);

        mockMvc.perform(metrics(instituteId, "requests", tenDaysAgo, tenDaysAgo.plusHours(4), 7200))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points[0].value").value(1500))
                .andExpect(jsonPath("$.points[1].value").value((Object) null));
        mockMvc.perform(metrics(instituteId, "hostCpu", tenDaysAgo, tenDaysAgo.plusHours(4), 7200))
                .andExpect(jsonPath("$.points[0].value").value(25.0));
        mockMvc.perform(metrics(instituteId, "hostDisk", tenDaysAgo, tenDaysAgo.plusHours(4), 7200))
                .andExpect(jsonPath("$.points[0].value").value(25.0));
    }

    @Test
    void givenARangeCrossingTheRawWindow_whenRequestsAreAsked_thenHourlyAndRawAreJoinedWithoutOverlap() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime boundary = now.minusDays(7);
        insertHourly(instituteId, boundary.minusHours(1), 60, 600, 0, 20.0);
        insertSample(instituteId, boundary.plusMinutes(5), 11, 0, 0, 50.0, null);

        mockMvc.perform(metrics(instituteId, "requests", boundary.minusHours(1), boundary.plusHours(1), 3600))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points[0].value").value(600))
                .andExpect(jsonPath("$.points[1].value").value(11));
    }

    @Test
    void givenAMetricNotSummarizedByHour_whenAnOlderRangeIsAsked_thenThereAreNoValues() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime tenDaysAgo = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusDays(10);
        insertHourly(instituteId, tenDaysAgo, 60, 600, 0, 20.0);

        mockMvc.perform(metrics(instituteId, "dbSize", tenDaysAgo, tenDaysAgo.plusHours(2), 3600))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summarizedByHour").value(false))
                .andExpect(jsonPath("$.points[0].value").value((Object) null));
    }

    @Test
    void givenInvalidParameters_whenMetricsAreAsked_thenTheAnswerIsBadRequest() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime from = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusHours(1);

        mockMvc.perform(metrics(instituteId, "gpu", from, from.plusMinutes(15), 60))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_METRIC"));
        mockMvc.perform(metrics(instituteId, "requests", from, from.plusHours(6), 60))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_METRICS_RANGE"));
        mockMvc.perform(metrics(instituteId, "requests", from, from.minusMinutes(1), 60))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenNoStep_whenMetricsAreAsked_thenADefaultStepKeepsTheSeriesWithinThreeHundredPoints() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime to = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS);

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/metrics")
                        .param("metric", "requests").param("from", to.minusDays(30).toString()).param("to", to.toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stepSeconds").value(8640))
                .andExpect(jsonPath("$.points.length()").value(300));
    }

    @Test
    void givenAnUnknownInstitute_whenMetricsAreAsked_thenTheAnswerIsNotFound() throws Exception {
        LocalDateTime from = LocalDateTime.now(clock).minusHours(1);

        mockMvc.perform(metrics(999999L, "requests", from, from.plusMinutes(15), 60)).andExpect(status().isNotFound());
        mockMvc.perform(routes(999999L, from, from.plusMinutes(15), "p95", 20)).andExpect(status().isNotFound());
    }

    @Test
    void givenTheDirectorOrNoSession_whenMetricsOrRoutesAreAsked_thenTheAnswerIsForbiddenOrUnauthorized() throws Exception {
        mockMvc.perform(get("/platform/institutes/1/metrics").param("metric", "requests")
                        .param("from", "2026-12-20T10:00:00").param("to", "2026-12-20T11:00:00")
                        .header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/1/metrics").param("metric", "requests")
                        .param("from", "2026-12-20T10:00:00").param("to", "2026-12-20T11:00:00"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/platform/institutes/1/routes")
                        .param("from", "2026-12-20T10:00:00").param("to", "2026-12-20T11:00:00")
                        .header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/1/routes")
                        .param("from", "2026-12-20T10:00:00").param("to", "2026-12-20T11:00:00"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void givenRoutesInManyReports_whenAskedSortedByP95_thenTheyAreAddedUpAndTheSlowestIsFirst() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime from = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusHours(1);
        String first = "[{\"method\":\"GET\",\"route\":\"/students/{id}\",\"count\":100,\"errors4xx\":2,\"errors5xx\":0,\"p95Ms\":180},{\"method\":\"POST\",\"route\":\"/auth/login\",\"count\":20,\"errors4xx\":15,\"errors5xx\":0,\"p95Ms\":420}]";
        String second = "[{\"method\":\"GET\",\"route\":\"/students/{id}\",\"count\":50,\"errors4xx\":1,\"errors5xx\":1,\"p95Ms\":300}]";
        insertSample(instituteId, from.plusMinutes(1), 1, 0, 0, 10.0, first);
        insertSample(instituteId, from.plusMinutes(2), 1, 0, 0, 10.0, second);

        mockMvc.perform(routes(instituteId, from, from.plusMinutes(30), "p95", 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routes.length()").value(2))
                .andExpect(jsonPath("$.routes[0].route").value("/auth/login"))
                .andExpect(jsonPath("$.routes[0].p95Ms").value(420))
                .andExpect(jsonPath("$.routes[1].route").value("/students/{id}"))
                .andExpect(jsonPath("$.routes[1].count").value(150))
                .andExpect(jsonPath("$.routes[1].errors4xx").value(3))
                .andExpect(jsonPath("$.routes[1].errors5xx").value(1))
                .andExpect(jsonPath("$.routes[1].p95Ms").value(300));
        mockMvc.perform(routes(instituteId, from, from.plusMinutes(30), "count", 1))
                .andExpect(jsonPath("$.routes.length()").value(1))
                .andExpect(jsonPath("$.routes[0].route").value("/students/{id}"));
    }

    @Test
    void givenARangeOlderThanTheRawWindow_whenRoutesAreAsked_thenTheStartIsClampedToTheRawWindow() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS);

        mockMvc.perform(routes(instituteId, now.minusDays(30), now, "p95", 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value(ISO_LOCAL_DATE_TIME.format(now.minusDays(7))))
                .andExpect(jsonPath("$.routes.length()").value(0));
    }

    @Test
    void givenInvalidParameters_whenRoutesAreAsked_thenTheAnswerIsBadRequest() throws Exception {
        register("Instituto Norte");
        Long instituteId = instituteId("Instituto Norte");
        LocalDateTime from = LocalDateTime.now(clock).minusHours(1);

        mockMvc.perform(routes(instituteId, from, from.plusMinutes(30), "slowest", 20))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ROUTE_QUERY"));
        mockMvc.perform(routes(instituteId, from, from.plusMinutes(30), "p95", 0)).andExpect(status().isBadRequest());
        mockMvc.perform(routes(instituteId, from, from.plusMinutes(30), "p95", 101)).andExpect(status().isBadRequest());
    }

    private MockHttpServletRequestBuilder metrics(Long instituteId, String metric, LocalDateTime from, LocalDateTime to, int step) {
        return get("/platform/institutes/" + instituteId + "/metrics")
                .param("metric", metric).param("from", from.toString()).param("to", to.toString()).param("step", String.valueOf(step))
                .header("Authorization", "Bearer " + adminToken);
    }

    private MockHttpServletRequestBuilder routes(Long instituteId, LocalDateTime from, LocalDateTime to, String sort, int limit) {
        return get("/platform/institutes/" + instituteId + "/routes")
                .param("from", from.toString()).param("to", to.toString()).param("sort", sort).param("limit", String.valueOf(limit))
                .header("Authorization", "Bearer " + adminToken);
    }

    private void insertSample(Long instituteId, LocalDateTime sampledAt, int requests, int errors4xx, int errors5xx, double cpu, String topRoutes) {
        jdbc.update("""
                insert into platform_instance_sample (
                    institute_id, sampled_at, window_seconds, partial, host_cpu_percent, host_mem_total_bytes, host_mem_available_bytes, host_disk_total_bytes,
                    jvm_heap_used_bytes, jvm_heap_max_bytes, requests_total, requests_4xx, requests_5xx, top_routes)
                values (?, ?, 60, false, ?, 1000, 750, 858993459200, 400, 800, ?, ?, ?, cast(? as jsonb))
                """, instituteId, sampledAt, cpu, requests, errors4xx, errors5xx, topRoutes);
    }

    private void insertHourly(Long instituteId, LocalDateTime hourStart, int samples, long requests, long diskFreeBytes, double cpu) {
        jdbc.update("""
                insert into platform_instance_sample_hourly (
                    institute_id, hour_start, samples, requests_total, requests_4xx, requests_5xx, host_cpu_percent_avg,
                    host_mem_available_bytes_min, host_disk_free_bytes_min)
                values (?, ?, ?, ?, 0, 0, ?, 750, ?)
                """, instituteId, hourStart, samples, requests, cpu, diskFreeBytes);
    }


    private String register(String name) throws Exception {
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"webAddress\":\"https://norte.example.org\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.credential");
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
