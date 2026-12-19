package com.red_escuela.backend.enrollment.repository;

public interface StudentAcademicSignalsRow {
    Long getStudentId();

    String getFirstName();

    String getLastName();

    String getDocumentNumber();

    Long getProgramId();

    String getProgramName();

    Long getFailedSubjects();

    Boolean getNoActivity();

    Boolean getImported();
}
