package com.red_escuela.backend.graduation.certificate.regular.specialist;

import com.red_escuela.backend.billing.api.StudentDebtSummariesQuery;
import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RegularDebtFactsReaderTest {

    private final StudentDebtSummariesQuery summariesQuery = mock(StudentDebtSummariesQuery.class);

    private RegularDebtFactsReader readerWhileBillingIs(BillingMode mode) {
        BillingModeGate billingModeGate = mock(BillingModeGate.class);
        when(billingModeGate.allows(any())).thenAnswer(call -> mode.isAtLeast(call.getArgument(0)));
        return new RegularDebtFactsReader(billingModeGate, summariesQuery);
    }

    @Test
    @Tag("D-546")
    void readsNoLocalDebtOutsideFullBilling() {
        for (BillingMode mode : List.of(BillingMode.OFF, BillingMode.MIRROR)) {
            assertThat(readerWhileBillingIs(mode).tracksDebt()).isFalse();
            assertThat(readerWhileBillingIs(mode).factsOf(List.of(1L))).isEmpty();
        }
        verifyNoInteractions(summariesQuery);
    }

    @Test
    void tracksDebtWhileBillingIsFull() {
        assertThat(readerWhileBillingIs(BillingMode.FULL).tracksDebt()).isTrue();
    }
}
