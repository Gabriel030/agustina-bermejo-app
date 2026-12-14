package com.red_escuela.backend.crm.budget.domain;

import java.time.LocalDate;
import java.time.Month;

public record DiscountBudgetPeriod(int year, int quarter) {

    public LocalDate start() {
        return LocalDate.of(year, Month.of((quarter - 1) * 3 + 1), 1);
    }

    public LocalDate end() {
        return start().plusMonths(3).minusDays(1);
    }
}
