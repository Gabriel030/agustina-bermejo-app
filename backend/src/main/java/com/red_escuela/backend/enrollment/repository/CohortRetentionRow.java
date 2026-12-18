package com.red_escuela.backend.enrollment.repository;

public interface CohortRetentionRow {
    Long getCohortId();

    String getCohortCode();

    Long getProgramId();

    String getProgramName();

    Long getEnrolled();

    Long getActive();

    Long getGraduated();

    Long getDroppedOut();

    Long getOtherWithdrawn();

    Double getAverageMonthsToGraduation();

    Boolean getIncludesImportedData();
}
