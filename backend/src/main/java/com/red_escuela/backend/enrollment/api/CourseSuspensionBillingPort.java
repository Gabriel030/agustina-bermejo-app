package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface CourseSuspensionBillingPort {

    CourseSuspensionMoney previewSettlement(List<Long> courseEnrollmentIds, YearMonth lastDictatedMonth, LocalDate suspendedOn);

    void settleSuspendedCourse(List<Long> courseEnrollmentIds, YearMonth lastDictatedMonth, LocalDate suspendedOn, String reason);
}
