package com.red_escuela.backend.enrollment.api;

public record StudentAcademicSignalsView(long studentId, String firstName, String lastName, String documentNumber,
                                         long programId, String programName, long failedSubjects, boolean noActivity,
                                         boolean imported) {
}
