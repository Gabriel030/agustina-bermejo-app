package com.red_escuela.backend.enrollment.repository;

public interface EnrollmentHeaderRow {

    Long getEnrollmentId();

    Long getStudentId();

    String getStudentDni();

    Long getOfferingId();

    String getOfferingName();
}
