package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.billing.entity.BankTransferReceiptStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AdmissionReceiptViewTest {

    @Test
    void approvedAndAppliedToDebtCountAsApprovedAndEveryOtherStatusDoesNot() {
        List<String> approved = Arrays.stream(BankTransferReceiptStatus.values())
                .map(Enum::name)
                .filter(status -> new AdmissionReceiptView(status, LocalDateTime.now()).isApproved())
                .toList();

        assertThat(approved).containsExactlyInAnyOrder("APPROVED", "APPLIED_TO_DEBT");
    }

    @Test
    void anUnknownStatusIsNotApproved() {
        assertThat(new AdmissionReceiptView(null, null).isApproved()).isFalse();
    }
}
