package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.billing.reporting.exception.UnknownMetricPanelException;

import java.util.Arrays;

public enum MetricPanel {
    ISSUED_INVOICES("issued-invoices"),
    DISCOUNTS("discounts"),
    OVERDUE_DETECTED("overdue-detected"),
    LATE_FEES("late-fees"),
    ON_TIME_PAYMENT("on-time-payment"),
    ON_TIME_BY_PROGRAM("on-time-by-program"),
    RECEIPTS("receipts"),
    COLLECTIONS_STOCK("collections-stock"),
    OVERDUE_STUDENTS_BY_AGE("overdue-students-by-age"),
    PAYMENT_STANDING_CHANGES("payment-standing-changes"),
    NIGHTLY_HEALTH("nightly-health"),
    ANNUAL_UPFRONT_DISCARDS("annual-upfront-discards");

    private final String path;

    MetricPanel(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }

    public static MetricPanel fromPath(String path) {
        return Arrays.stream(values())
                .filter(panel -> panel.path.equals(path))
                .findFirst()
                .orElseThrow(() -> new UnknownMetricPanelException(path));
    }
}
