package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.collections.service.OverdueContactSegment;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OverdueDebtAudienceTest {

    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final OverdueContactSegment segment = mock(OverdueContactSegment.class);
    private final OverdueDebtAudience audience = new OverdueDebtAudience(billingMode, segment, Clock.systemUTC());

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"OFF", "MIRROR"})
    @Tag("D-546")
    void offersNoDebtorSegmentOutsideFullBilling(BillingMode mode) {
        when(billingMode.currentMode()).thenReturn(mode);

        assertThat(audience.isAvailable()).isFalse();
        assertThat(audience.overdueStudentIds()).isEmpty();
        verifyNoInteractions(segment);
    }

    @Test
    void offersTheDebtorSegmentWhileBillingIsFull() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);

        assertThat(audience.isAvailable()).isTrue();
        assertThat(audience.overdueStudentIds()).hasValueSatisfying(ids -> assertThat(ids).isEmpty());
    }
}
