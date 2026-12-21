package com.red_escuela.backend.attendance.repository;

import java.math.BigDecimal;

public interface EnrollmentAttendanceCounts {
    Long getEnrollmentId();

    Long getTotal();

    Long getPresent();

    Long getAbsences();

    Long getPending();

    BigDecimal getAbsenceLoad();

    Integer getClassHourMinutes();

    Integer getReinstated();
}
