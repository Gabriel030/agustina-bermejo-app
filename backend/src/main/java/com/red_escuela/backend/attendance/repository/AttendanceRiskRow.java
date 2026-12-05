package com.red_escuela.backend.attendance.repository;

import java.time.LocalDate;

public interface AttendanceRiskRow {
    Long getEnrollmentId();

    Long getStudentId();

    String getFirstName();

    String getLastName();

    String getDocumentNumber();

    Long getProgramId();

    String getProgramName();

    String getSubjectName();

    String getSectionName();

    LocalDate getLastClassDate();

    Long getTotalCount();
}
