package com.red_escuela.backend.enrollment.repository;

public interface FinalExamCandidateRow {
    Long getEnrollmentId();

    Long getPersonId();

    String getName();

    String getLastname();

    String getDni();

    String getTitleName();
}
