package com.red_escuela.backend.enrollment.api;

public record CohortRetentionRowView(long cohortId, String cohortCode, long programId, String programName, long enrolled,
                                     long active, long graduated, long droppedOut, long otherWithdrawn,
                                     Double averageMonthsToGraduation, Double medianMonthsToGraduation,
                                     Double p25MonthsToGraduation, Double p75MonthsToGraduation, Integer plannedYears,
                                     long startedCoursework, long reachedHalfway,
                                     boolean includesImportedData) {
}
