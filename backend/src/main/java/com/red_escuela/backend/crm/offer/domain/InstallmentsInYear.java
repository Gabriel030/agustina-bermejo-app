package com.red_escuela.backend.crm.offer.domain;

import java.time.LocalDate;

public final class InstallmentsInYear {

    private static final int MONTHS_IN_YEAR = 12;

    private InstallmentsInYear() {
    }

    public static int of(int coveredInstallments, LocalDate firstInstallmentMonth) {
        int remainingInYear = MONTHS_IN_YEAR - firstInstallmentMonth.getMonthValue() + 1;
        return Math.max(1, Math.min(coveredInstallments, remainingInYear));
    }
}
