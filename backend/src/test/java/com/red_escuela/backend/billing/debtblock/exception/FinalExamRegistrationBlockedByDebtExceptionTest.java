package com.red_escuela.backend.billing.debtblock.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FinalExamRegistrationBlockedByDebtExceptionTest {

    @Test
    void messageDoesNotExposeAmountsOrCounts() {
        FinalExamRegistrationBlockedByDebtException exception = new FinalExamRegistrationBlockedByDebtException();

        assertThat(exception.getMessage()).isEqualTo("No puede inscribirse por deuda pendiente");
    }
}
