package com.red_escuela.backend.crm.budget.domain;

import java.time.LocalDate;

public record DiscountBudgetPeriod(int year) {

    public LocalDate start() {
        return LocalDate.of(year, 1, 1);
    }

    public LocalDate end() {
        return LocalDate.of(year, 12, 31);
    }
}
