package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.billing.api.StudentPaymentsReceivedQuery;
import com.red_escuela.backend.crm.collection.domain.PaymentPromiseEvaluator;
import com.red_escuela.backend.crm.collection.domain.PaymentPromiseStatus;
import com.red_escuela.backend.crm.collection.entity.PaymentPromise;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class PaymentPromiseStatusResolver {

    private final StudentPaymentsReceivedQuery paymentsReceivedQuery;
    private final Clock clock;

    public PaymentPromiseStatusResolver(StudentPaymentsReceivedQuery paymentsReceivedQuery, Clock clock) {
        this.paymentsReceivedQuery = paymentsReceivedQuery;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PaymentPromiseStatus resolve(PaymentPromise promise, Long studentId) {
        if (promise.isBrokenFlagged()) {
            return PaymentPromiseStatus.BROKEN;
        }
        Money promised = promise.promisedMoney();
        Currency currency = promised == null ? Currency.ARS : promised.currency();
        Money received = paymentsReceivedQuery.approvedBetween(studentId, promise.getRegisteredAt().toLocalDate(),
                promise.getPromisedDate(), currency);
        return PaymentPromiseEvaluator.statusOf(promise.getPromisedDate(), PaymentPromiseEvaluator.covers(received, promised),
                LocalDate.now(clock));
    }
}
