package com.red_escuela.backend.shared.scheduling;

import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

final class ScheduleInterval {

    private static final int MAX_OCCURRENCES = 3000;
    private static final int HORIZON_DAYS = 400;

    private ScheduleInterval() {
    }

    static Optional<Duration> longestGap(Scheduled scheduled, Environment environment, ZonedDateTime from) {
        String cron = resolve(scheduled.cron(), environment);
        if (StringUtils.hasText(cron) && !Scheduled.CRON_DISABLED.equals(cron)) {
            return cronGap(cron, zone(scheduled, environment), from);
        }
        Optional<Duration> delay = fixed(scheduled.fixedDelay(), scheduled.fixedDelayString(), environment);
        return delay.isPresent() ? delay : fixed(scheduled.fixedRate(), scheduled.fixedRateString(), environment);
    }

    private static Optional<Duration> cronGap(String cron, ZoneId zone, ZonedDateTime from) {
        CronExpression expression = CronExpression.parse(cron);
        ZonedDateTime limit = from.withZoneSameInstant(zone).plusDays(HORIZON_DAYS);
        ZonedDateTime previous = expression.next(from.withZoneSameInstant(zone));
        Duration longest = null;
        for (int i = 0; i < MAX_OCCURRENCES && previous != null; i++) {
            ZonedDateTime next = expression.next(previous);
            if (next == null || next.isAfter(limit)) {
                break;
            }
            Duration gap = Duration.between(previous, next);
            if (longest == null || gap.compareTo(longest) > 0) {
                longest = gap;
            }
            previous = next;
        }
        return Optional.ofNullable(longest);
    }

    private static Optional<Duration> fixed(long millis, String text, Environment environment) {
        if (millis > 0) {
            return Optional.of(Duration.ofMillis(millis));
        }
        String resolved = resolve(text, environment);
        if (!StringUtils.hasText(resolved)) {
            return Optional.empty();
        }
        String value = resolved.trim();
        return Optional.of(value.startsWith("P") || value.startsWith("p") ? Duration.parse(value) : Duration.ofMillis(Long.parseLong(value)));
    }

    private static ZoneId zone(Scheduled scheduled, Environment environment) {
        String zone = resolve(scheduled.zone(), environment);
        return StringUtils.hasText(zone) ? ZoneId.of(zone) : ZoneId.systemDefault();
    }

    private static String resolve(String value, Environment environment) {
        return value == null ? "" : environment.resolvePlaceholders(value);
    }
}
