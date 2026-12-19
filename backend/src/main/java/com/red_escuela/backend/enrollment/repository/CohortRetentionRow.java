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

    Double getMedianMonthsToGraduation();

    Double getP25MonthsToGraduation();

    Double getP75MonthsToGraduation();

    Integer getPlannedYears();

    Long getStartedCoursework();

    Long getReachedHalfway();

    Boolean getIncludesImportedData();
}
