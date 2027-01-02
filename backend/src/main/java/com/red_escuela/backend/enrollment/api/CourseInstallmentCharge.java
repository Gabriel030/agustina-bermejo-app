package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.domain.Money;

import java.time.YearMonth;

public record CourseInstallmentCharge(YearMonth period, Money amount) {
}
