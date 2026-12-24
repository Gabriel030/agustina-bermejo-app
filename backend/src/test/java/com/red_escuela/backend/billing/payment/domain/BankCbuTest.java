package com.red_escuela.backend.billing.payment.domain;

import com.red_escuela.backend.billing.payment.exception.InvalidBankCbuException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankCbuTest {

    static String validCbu() {
        return BankCbuFixtures.valid(12345);
    }

    @Test
    void cbuWithValidCheckDigitsIsAccepted() {
        assertThat(BankCbu.of(validCbu()).value()).isEqualTo(validCbu());
    }

    @Test
    void surroundingWhitespaceIsStripped() {
        assertThat(BankCbu.of(" " + validCbu() + " ").value()).isEqualTo(validCbu());
    }

    @Test
    void changedDigitIsRejected() {
        String cbu = validCbu();
        char changed = cbu.charAt(10) == '9' ? '0' : (char) (cbu.charAt(10) + 1);
        String tampered = cbu.substring(0, 10) + changed + cbu.substring(11);
        assertThatThrownBy(() -> BankCbu.of(tampered)).isInstanceOf(InvalidBankCbuException.class);
    }

    @Test
    void wrongLengthAndLettersAreRejected() {
        String cbu = validCbu();
        for (String invalid : new String[] {cbu.substring(1), cbu + "0", cbu.substring(0, 21) + "A", "", "1111111111111111111111"}) {
            assertThatThrownBy(() -> BankCbu.of(invalid)).isInstanceOf(InvalidBankCbuException.class);
        }
    }
}
