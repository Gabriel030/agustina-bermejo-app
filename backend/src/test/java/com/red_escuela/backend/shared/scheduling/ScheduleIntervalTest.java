package com.red_escuela.backend.shared.scheduling;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleIntervalTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2026, 12, 19, 10, 0, 0, 0, ZoneId.of("America/Argentina/Buenos_Aires"));

    private final MockEnvironment environment = new MockEnvironment().withProperty("app.timezone", "America/Argentina/Buenos_Aires");

    private Duration gapOf(String methodName) throws NoSuchMethodException {
        Scheduled scheduled = Samples.class.getDeclaredMethod(methodName).getAnnotation(Scheduled.class);
        return ScheduleInterval.longestGap(scheduled, environment, NOW).orElseThrow();
    }

    @Test
    void aDailyCronHasAGapOfOneDay() throws Exception {
        assertThat(gapOf("daily")).isEqualTo(Duration.ofDays(1));
    }

    @Test
    void anEveryMinuteCronHasAGapOfOneMinute() throws Exception {
        assertThat(gapOf("everyMinute")).isEqualTo(Duration.ofMinutes(1));
    }

    @Test
    void aWeekdayWindowCronCountsTheWeekendAsItsLongestGap() throws Exception {
        assertThat(gapOf("weekdayWindow")).isEqualTo(Duration.ofHours(70).plusMinutes(10));
    }

    @Test
    void aMonthlyCronHasAGapOfItsLongestMonth() throws Exception {
        assertThat(gapOf("monthly")).isEqualTo(Duration.ofDays(31));
    }

    @Test
    void aFixedDelayStringIsParsedAsADuration() throws Exception {
        assertThat(gapOf("fixedDelayIso")).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    void aPlaceholderFallsBackToItsDefault() throws Exception {
        assertThat(gapOf("fixedDelayPlaceholder")).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void aFixedRateInMillisecondsIsConverted() throws Exception {
        assertThat(gapOf("fixedRateMillis")).isEqualTo(Duration.ofSeconds(2));
    }

    static class Samples {

        @Scheduled(cron = "0 15 3 * * *", zone = "${app.timezone}")
        void daily() {
        }

        @Scheduled(cron = "0 * * * * *", zone = "${app.timezone}")
        void everyMinute() {
        }

        @Scheduled(cron = "0 */10 9-10 * * MON-FRI", zone = "${app.timezone}")
        void weekdayWindow() {
        }

        @Scheduled(cron = "0 0 4 1 * *", zone = "${app.timezone}")
        void monthly() {
        }

        @Scheduled(fixedDelayString = "PT5M")
        void fixedDelayIso() {
        }

        @Scheduled(fixedDelayString = "${app.missing.tick:PT30S}")
        void fixedDelayPlaceholder() {
        }

        @Scheduled(fixedRate = 2000)
        void fixedRateMillis() {
        }
    }
}
