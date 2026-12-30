package com.red_escuela.backend.platform.domain;

public record InstanceLastReportView(InstanceLastReport report, InstanceLastHourSummary lastHour) {

    public static InstanceLastReportView neverReported() {
        return new InstanceLastReportView(null, null);
    }

    public static InstanceLastReportView of(InstanceLastReport report, InstanceLastHourSummary lastHour) {
        return new InstanceLastReportView(report, lastHour);
    }
}
