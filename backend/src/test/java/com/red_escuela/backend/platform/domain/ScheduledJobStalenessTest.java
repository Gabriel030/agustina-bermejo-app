package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduledJobStalenessTest {

    private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");
    private static final long INTERVAL = 3600;
    private static final long LIMIT = (long) (1.25 * INTERVAL + 900);

    private static ScheduledJobReading job(String name, long secondsSinceSuccess, Long expected) {
        return new ScheduledJobReading(name, NOW.getEpochSecond() - secondsSinceSuccess, expected);
    }

    @Test
    void givenAJobExactlyAtTheLimit_whenChecked_thenItIsNotStaleAndOneSecondLaterItIs() {
        assertThat(ScheduledJobStaleness.isStale(job("SomeJob", LIMIT, INTERVAL), NOW)).isFalse();
        assertThat(ScheduledJobStaleness.isStale(job("SomeJob", LIMIT + 1, INTERVAL), NOW)).isTrue();
    }

    @Test
    void givenAJobWithoutExpectedInterval_whenChecked_thenItIsNeverStale() {
        assertThat(ScheduledJobStaleness.isStale(job("SomeJob", 999_999, null), NOW)).isFalse();
    }

    @Test
    void givenStaleCriticalAndOrdinaryJobs_whenCounted_thenEachGroupIsCountedApart() {
        List<ScheduledJobReading> readings = List.of(
                job("NightlyBillingJob", LIMIT + 10, INTERVAL),
                job("SomeJob", LIMIT + 10, INTERVAL),
                job("OtherJob", LIMIT + 10, INTERVAL),
                job("EmailDeliveryDispatchJob", 10, INTERVAL));

        assertThat(ScheduledJobStaleness.countStale(readings, NOW, true)).isEqualTo(1);
        assertThat(ScheduledJobStaleness.countStale(readings, NOW, false)).isEqualTo(2);
    }

    @Test
    void givenTheAlertRules_whenCriticalJobsAreCompared_thenTheCodeListMatchesAlertsYml() throws IOException {
        String alerts = Files.readString(Path.of("..", "deploy", "monitoring", "prometheus", "alerts.yml"));
        Matcher matcher = Pattern.compile("alert: CriticalScheduledJobStale.*?exported_job=~\"([^\"]+)\"", Pattern.DOTALL).matcher(alerts);
        assertThat(matcher.find()).isTrue();

        Set<String> alertJobs = Arrays.stream(matcher.group(1).split("\\|")).collect(Collectors.toSet());

        assertThat(ScheduledJobStaleness.CRITICAL_JOBS).isEqualTo(alertJobs);
    }
}
