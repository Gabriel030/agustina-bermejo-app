package com.red_escuela.backend.billing.payment.domain;

import com.red_escuela.backend.billing.payment.exception.InvalidBankAliasException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankAliasTest {

    @Test
    void aliasIsNormalizedToUppercase() {
        assertThat(BankAlias.of("mi.alias.pago").value()).isEqualTo("MI.ALIAS.PAGO");
    }

    @Test
    void lengthBoundariesSixAndTwentyAreAccepted() {
        assertThat(BankAlias.of("a".repeat(6)).value()).hasSize(6);
        assertThat(BankAlias.of("a".repeat(20)).value()).hasSize(20);
    }

    @Test
    void tooShortTooLongOrWithSpacesAreRejected() {
        for (String invalid : new String[] {"a".repeat(5), "a".repeat(21), "mi alias", "alias_pago", "alías.pago"}) {
            assertThatThrownBy(() -> BankAlias.of(invalid)).isInstanceOf(InvalidBankAliasException.class);
        }
    }
}
