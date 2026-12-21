package com.red_escuela.backend.crm.collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseSort;
import com.red_escuela.backend.crm.collection.domain.PaymentPromiseEvaluator;
import com.red_escuela.backend.crm.collection.domain.PaymentPromiseStatus;
import com.red_escuela.backend.crm.collection.exception.CollectionSortInvalidException;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PaymentPromiseEvaluatorTest {

    private static final LocalDate PROMISED = LocalDate.of(2027, 3, 28);

    private static Money ars(String amount) {
        return new Money(new BigDecimal(amount), Currency.ARS);
    }

    @Test
    void aPaymentEqualToThePromisedAmountCoversIt() {
        assertThat(PaymentPromiseEvaluator.covers(ars("100.00"), ars("100.00"))).isTrue();
    }

    @Test
    void aPaymentBelowThePromisedAmountDoesNotCoverIt() {
        assertThat(PaymentPromiseEvaluator.covers(ars("99.99"), ars("100.00"))).isFalse();
    }

    @Test
    void anyPositivePaymentCoversAPromiseWithoutAmount() {
        assertThat(PaymentPromiseEvaluator.covers(ars("0.01"), null)).isTrue();
        assertThat(PaymentPromiseEvaluator.covers(ars("0.00"), null)).isFalse();
    }

    @Test
    void aCoveredPromiseIsFulfilledEvenBeforeItsDate() {
        assertThat(PaymentPromiseEvaluator.statusOf(PROMISED, true, PROMISED.minusDays(2)))
                .isEqualTo(PaymentPromiseStatus.FULFILLED);
    }

    @Test
    void anUncoveredPromiseIsPendingUntilTheEndOfItsDate() {
        assertThat(PaymentPromiseEvaluator.statusOf(PROMISED, false, PROMISED)).isEqualTo(PaymentPromiseStatus.PENDING);
    }

    @Test
    void anUncoveredPromiseIsBrokenTheDayAfter() {
        assertThat(PaymentPromiseEvaluator.statusOf(PROMISED, false, PROMISED.plusDays(1)))
                .isEqualTo(PaymentPromiseStatus.BROKEN);
    }

    @Test
    void theDefaultSortIsDaysOverdueDescending() {
        assertThat(CollectionCaseSort.parse(null)).isEqualTo(CollectionCaseSort.defaultSort());
        assertThat(CollectionCaseSort.parse(" ")).isEqualTo(CollectionCaseSort.defaultSort());
    }

    @Test
    void everyColumnOfTheScreenIsASortableColumn() {
        for (String column : new String[] {"name", "days", "promise", "assignee", "lastContact", "nextTask"}) {
            assertThat(CollectionCaseSort.parse(column + ",asc")).isNotNull();
        }
    }

    @Test
    void anUnknownSortColumnIsRejected() {
        assertThatThrownBy(() -> CollectionCaseSort.parse("balance,asc")).isInstanceOf(CollectionSortInvalidException.class);
        assertThatThrownBy(() -> CollectionCaseSort.parse("days,asc,extra")).isInstanceOf(CollectionSortInvalidException.class);
    }
}
