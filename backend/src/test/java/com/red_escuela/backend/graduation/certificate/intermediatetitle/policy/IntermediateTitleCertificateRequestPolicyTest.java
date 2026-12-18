package com.red_escuela.backend.graduation.certificate.intermediatetitle.policy;

import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class IntermediateTitleCertificateRequestPolicyTest {

    private final IntermediateTitleCertificateRequestPolicy policy = new IntermediateTitleCertificateRequestPolicy();

    private IntermediateTitleCertificateRequestInput input(boolean allowsRequests, boolean eligible, boolean hasCertificate,
                                                           boolean hasOpenRequest, boolean byStudent, BillingMode mode,
                                                           boolean overdueDebt) {
        return new IntermediateTitleCertificateRequestInput(allowsRequests, eligible, hasCertificate, hasOpenRequest, byStudent, mode,
                overdueDebt);
    }

    @Test
    void eligibleStudentWithoutDebtHasNoBlocker() {
        assertThat(policy.firstBlockerOf(input(true, true, false, false, true, BillingMode.FULL, false))).isEmpty();
    }

    @Test
    void notEligibleTitleIsBlocked() {
        assertThat(policy.firstBlockerOf(input(true, false, false, false, true, BillingMode.OFF, false)))
                .contains(IntermediateTitleCertificateBlocker.TITLE_NOT_ELIGIBLE);
    }

    @Test
    void enrollmentThatDoesNotAllowRequestsIsBlocked() {
        assertThat(policy.firstBlockerOf(input(false, true, false, false, true, BillingMode.OFF, false)))
                .contains(IntermediateTitleCertificateBlocker.ENROLLMENT_NOT_ACTIVE);
    }

    @Test
    void validCertificateBlocksBeforeAnythingElse() {
        assertThat(policy.firstBlockerOf(input(false, false, true, true, true, BillingMode.FULL, true)))
                .contains(IntermediateTitleCertificateBlocker.CERTIFICATE_ALREADY_ISSUED);
    }

    @Test
    void openRequestBlocksBeforeEligibility() {
        assertThat(policy.firstBlockerOf(input(true, false, false, true, true, BillingMode.OFF, false)))
                .contains(IntermediateTitleCertificateBlocker.REQUEST_ALREADY_OPEN);
    }

    @Test
    void overdueDebtBlocksTheStudentOnlyWhenBillingIsFull() {
        assertThat(policy.firstBlockerOf(input(true, true, false, false, true, BillingMode.FULL, true)))
                .contains(IntermediateTitleCertificateBlocker.PENDING_PAYMENTS);
        assertThat(policy.firstBlockerOf(input(true, true, false, false, true, BillingMode.OFF, true))).isEmpty();
    }

    @Test
    void mirrorBillingBlocksTheStudentBecauseDebtIsNotAuthoritative() {
        assertThat(policy.firstBlockerOf(input(true, true, false, false, true, BillingMode.MIRROR, false)))
                .contains(IntermediateTitleCertificateBlocker.PENDING_PAYMENTS);
    }

    @Test
    void staffInitiatedRequestIgnoresDebt() {
        Optional<IntermediateTitleCertificateBlocker> blocker = policy.firstBlockerOf(
                input(true, true, false, false, false, BillingMode.FULL, true));

        assertThat(blocker).isEmpty();
    }
}
