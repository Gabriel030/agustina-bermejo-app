package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDateTime;

public record DebtBlockDecision(boolean allowed, int overdueDocuments, Money overdueAmount, LocalDateTime exceptionExpiresAt, boolean paymentUnderReview) {

    public static DebtBlockDecision notChecked() {
        return new DebtBlockDecision(true, 0, Money.zero(Currency.ARS), null, false);
    }

    public static DebtBlockDecision allowedByException(LocalDateTime exceptionExpiresAt) {
        return new DebtBlockDecision(true, 0, Money.zero(Currency.ARS), exceptionExpiresAt, false);
    }

    public static DebtBlockDecision of(boolean allowed, int overdueDocuments, Money overdueAmount, boolean paymentUnderReview) {
        return new DebtBlockDecision(allowed, overdueDocuments, overdueAmount, null, paymentUnderReview);
    }
}
