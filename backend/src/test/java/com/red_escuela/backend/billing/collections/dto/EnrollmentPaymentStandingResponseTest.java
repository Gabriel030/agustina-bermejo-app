package com.red_escuela.backend.billing.collections.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.billing.entity.EnrollmentPaymentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class EnrollmentPaymentStandingResponseTest {

    @Test
    void upToDateStandingKeepsSuspendedSinceNull() {
        EnrollmentPaymentStandingView view = new EnrollmentPaymentStandingView(4L, 9L, EnrollmentPaymentStatus.UP_TO_DATE, null,
                LocalDateTime.of(2026, 12, 1, 10, 0));

        EnrollmentPaymentStandingResponse response = EnrollmentPaymentStandingResponse.from(view);

        assertThat(response.suspendedSince()).isNull();
        assertThat(response.status()).isEqualTo("UP_TO_DATE");
    }

    @Test
    void suspendedStandingKeepsItsSuspensionDate() {
        EnrollmentPaymentStandingView view = new EnrollmentPaymentStandingView(4L, 9L, EnrollmentPaymentStatus.SUSPENDED,
                LocalDate.of(2026, 12, 1), LocalDateTime.of(2026, 12, 1, 10, 0));

        EnrollmentPaymentStandingResponse response = EnrollmentPaymentStandingResponse.from(view);

        assertThat(response.suspendedSince()).isEqualTo(LocalDate.of(2026, 12, 1));
    }
}
