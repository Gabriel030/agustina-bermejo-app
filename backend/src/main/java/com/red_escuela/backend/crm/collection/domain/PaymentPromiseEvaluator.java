package com.red_escuela.backend.crm.collection.domain;

import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;

public final class PaymentPromiseEvaluator {

    private PaymentPromiseEvaluator() {
    }

    public static boolean covers(Money received, Money promised) {
        if (promised == null) {
            return received.amount().signum() > 0;
        }
        return received.currency() == promised.currency() && received.amount().compareTo(promised.amount()) >= 0;
    }

    public static PaymentPromiseStatus statusOf(LocalDate promisedDate, boolean covered, LocalDate today) {
        if (covered) {
            return PaymentPromiseStatus.FULFILLED;
        }
        return today.isAfter(promisedDate) ? PaymentPromiseStatus.BROKEN : PaymentPromiseStatus.PENDING;
    }
}
