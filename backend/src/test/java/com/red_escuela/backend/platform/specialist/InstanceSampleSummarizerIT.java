package com.red_escuela.backend.platform.specialist;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class InstanceSampleSummarizerIT extends AbstractIntegrationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 12, 30, 0);

    @Autowired
    private InstanceSampleSummarizer summarizer;

    @Autowired
    private JdbcTemplate jdbc;

    private Long instituteId;

    @BeforeEach
    void registerInstitute() {
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        jdbc.update("insert into person (name, last_name, dni, email, username, address_id) values ('Seed', 'Summary', '30111999', 'summary@example.com', 'seed.summary', ?)", addressId);
        Long personId = jdbc.queryForObject("select max(id) from person where username = 'seed.summary'", Long.class);
        instituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values ('Instituto Resumen', 'https://resumen.example.org', now(), ?) returning id",
                Long.class, personId);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from platform_instance_sample_hourly");
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute where id = ?", instituteId);
        jdbc.update("delete from person where username = 'seed.summary'");
    }

    @Test
    void givenSamplesOfAClosedHour_whenSummarizing_thenOneHourlyRowAggregatesThem() {
        sample("2026-12-21 10:05:00", 100, 4, 1, 200, "20.00", 500L, 900L, 3);
        sample("2026-12-21 10:35:00", 300, 6, 3, 450, "40.00", 300L, 800L, 7);

        summarizer.summarize(NOW);

        Map<String, Object> hourly = jdbc.queryForMap("select * from platform_instance_sample_hourly where institute_id = ? and hour_start = '2026-12-21 10:00:00'", instituteId);
        assertThat(hourly.get("samples")).isEqualTo(2);
        assertThat(hourly.get("requests_total")).isEqualTo(400L);
        assertThat(hourly.get("requests_4xx")).isEqualTo(10L);
        assertThat(hourly.get("requests_5xx")).isEqualTo(4L);
        assertThat(hourly.get("latency_p95_ms_max")).isEqualTo(450);
        assertThat(hourly.get("host_cpu_percent_avg")).hasToString("30.00");
        assertThat(hourly.get("host_mem_available_bytes_min")).isEqualTo(300L);
        assertThat(hourly.get("host_disk_free_bytes_min")).isEqualTo(800L);
        assertThat(((Number) hourly.get("pool_active_max")).intValue()).isEqualTo(7);
    }

    @Test
    void givenSamplesOfTheOpenHour_whenSummarizing_thenThatHourIsNotSummarizedYet() {
        sample("2026-12-21 12:10:00", 100, 0, 0, 100, "10.00", 500L, 900L, 1);

        summarizer.summarize(NOW);

        assertThat(hourlyCount()).isZero();
    }

    @Test
    void givenAnAlreadySummarizedHour_whenSummarizingAgain_thenItIsNotDuplicated() {
        sample("2026-12-21 10:05:00", 100, 4, 1, 200, "20.00", 500L, 900L, 3);

        summarizer.summarize(NOW);
        summarizer.summarize(NOW);

        assertThat(hourlyCount()).isEqualTo(1);
    }

    @Test
    void givenSamplesOlderThanTheRawRetention_whenSummarizing_thenTheyAreSummarizedAndThenPurged() {
        sample("2026-12-10 08:05:00", 100, 4, 1, 200, "20.00", 500L, 900L, 3);
        sample("2026-12-20 08:05:00", 100, 4, 1, 200, "20.00", 500L, 900L, 3);

        summarizer.summarize(NOW);

        List<LocalDateTime> remaining = jdbc.queryForList("select sampled_at from platform_instance_sample", LocalDateTime.class);
        assertThat(remaining).containsExactly(LocalDateTime.of(2026, 12, 20, 8, 5, 0));
        assertThat(hourlyCount()).isEqualTo(2);
    }

    @Test
    void givenHourlyRowsOlderThanTheHourlyRetention_whenSummarizing_thenTheyArePurged() {
        jdbc.update("insert into platform_instance_sample_hourly (institute_id, hour_start, samples, requests_total, requests_4xx, requests_5xx) values (?, '2025-10-01 08:00:00', 60, 1, 0, 0)", instituteId);
        jdbc.update("insert into platform_instance_sample_hourly (institute_id, hour_start, samples, requests_total, requests_4xx, requests_5xx) values (?, '2026-06-01 08:00:00', 60, 1, 0, 0)", instituteId);

        summarizer.summarize(NOW);

        List<LocalDateTime> remaining = jdbc.queryForList("select hour_start from platform_instance_sample_hourly", LocalDateTime.class);
        assertThat(remaining).containsExactly(LocalDateTime.of(2026, 6, 1, 8, 0, 0));
    }

    private int hourlyCount() {
        return jdbc.queryForObject("select count(*) from platform_instance_sample_hourly where institute_id = ?", Integer.class, instituteId);
    }

    private void sample(String sampledAt, int requests, int errors4xx, int errors5xx, int p95, String cpu, long memAvailable, long diskFree, int poolActive) {
        jdbc.update(
                "insert into platform_instance_sample (institute_id, sampled_at, window_seconds, requests_total, requests_4xx, requests_5xx, latency_p95_ms, host_cpu_percent, host_mem_available_bytes, host_disk_free_bytes, pool_active) values (?, ?::timestamp, 60, ?, ?, ?, ?, ?::numeric, ?, ?, ?)",
                instituteId, sampledAt, requests, errors4xx, errors5xx, p95, cpu, memAvailable, diskFree, poolActive);
    }
}
