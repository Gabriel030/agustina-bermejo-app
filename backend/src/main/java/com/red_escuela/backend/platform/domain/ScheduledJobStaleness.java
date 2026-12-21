package com.red_escuela.backend.platform.domain;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class ScheduledJobStaleness {

    public static final Set<String> CRITICAL_JOBS = Set.of(
            "ActivateDueConfigurationVersionsJob",
            "ActivateDuePriceVersionsJob",
            "EmailDeliveryDispatchJob",
            "EventPublicationResubmissionJob",
            "FailedInvoiceRetryJob",
            "MissedBillingRunAlertJob",
            "MissedMonthlyInvoiceRunAlertJob",
            "MonthlyInvoiceIssuanceJob",
            "MpWebhookReceivedEventReprocessingJob",
            "NightlyBillingJob");

    private static final double EXPECTED_INTERVAL_MULTIPLIER = 1.25;
    private static final long GRACE_SECONDS = 900;

    private ScheduledJobStaleness() {
    }

    public static boolean isStale(ScheduledJobReading reading, Instant now) {
        if (reading.expectedIntervalSeconds() == null) {
            return false;
        }
        double allowedSeconds = EXPECTED_INTERVAL_MULTIPLIER * reading.expectedIntervalSeconds() + GRACE_SECONDS;
        return now.getEpochSecond() - reading.lastSuccessEpochSeconds() > allowedSeconds;
    }

    public static int countStale(List<ScheduledJobReading> readings, Instant now, boolean critical) {
        return (int) readings.stream()
                .filter(reading -> CRITICAL_JOBS.contains(reading.job()) == critical)
                .filter(reading -> isStale(reading, now))
                .count();
    }
}
