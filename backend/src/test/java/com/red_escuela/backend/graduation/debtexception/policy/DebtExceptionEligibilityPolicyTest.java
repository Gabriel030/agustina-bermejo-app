package com.red_escuela.backend.graduation.debtexception.policy;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DebtExceptionEligibilityPolicyTest {

    private final DebtExceptionEligibilityPolicy policy = new DebtExceptionEligibilityPolicy();

    @Test
    void studentWithPositiveDebtIsEligible() {
        assertThat(policy.isEligible(ars(15000))).isTrue();
    }

    @Test
    void studentWithOneCentOfDebtIsEligible() {
        assertThat(policy.isEligible(Money.of(new BigDecimal("0.01"), Currency.ARS))).isTrue();
    }

    @Test
    void studentWithZeroDebtIsNotEligible() {
        assertThat(policy.isEligible(Money.zero(Currency.ARS))).isFalse();
    }
}
