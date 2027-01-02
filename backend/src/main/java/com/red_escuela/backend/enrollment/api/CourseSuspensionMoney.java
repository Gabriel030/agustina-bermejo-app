package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;

public record CourseSuspensionMoney(boolean billingEnabled, int installmentsToCancel, Money amountToCancel, int studentsWithCredit,
                                    Money amountToCredit, int blockedInvoices) {

    public static CourseSuspensionMoney withoutBilling() {
        return new CourseSuspensionMoney(false, 0, Money.zero(Currency.ARS), 0, Money.zero(Currency.ARS), 0);
    }
}
