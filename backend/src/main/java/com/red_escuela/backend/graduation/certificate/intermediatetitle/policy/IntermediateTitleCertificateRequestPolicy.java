package com.red_escuela.backend.graduation.certificate.intermediatetitle.policy;

import com.red_escuela.backend.shared.module.BillingMode;

import java.util.Objects;
import java.util.Optional;

public class IntermediateTitleCertificateRequestPolicy {

    public Optional<IntermediateTitleCertificateBlocker> firstBlockerOf(IntermediateTitleCertificateRequestInput input) {
        Objects.requireNonNull(input, "input");
        if (input.hasValidCertificate()) {
            return Optional.of(IntermediateTitleCertificateBlocker.CERTIFICATE_ALREADY_ISSUED);
        }
        if (input.hasOpenRequest()) {
            return Optional.of(IntermediateTitleCertificateBlocker.REQUEST_ALREADY_OPEN);
        }
        if (!input.enrollmentAllowsRequests()) {
            return Optional.of(IntermediateTitleCertificateBlocker.ENROLLMENT_NOT_ACTIVE);
        }
        if (!input.titleEligible()) {
            return Optional.of(IntermediateTitleCertificateBlocker.TITLE_NOT_ELIGIBLE);
        }
        if (input.initiatedByStudent() && blocksForPayments(input)) {
            return Optional.of(IntermediateTitleCertificateBlocker.PENDING_PAYMENTS);
        }
        return Optional.empty();
    }

    private boolean blocksForPayments(IntermediateTitleCertificateRequestInput input) {
        BillingMode mode = Objects.requireNonNull(input.billingMode(), "billingMode");
        return switch (mode) {
            case OFF -> false;
            case MIRROR -> true;
            case FULL -> input.hasOverdueDebt();
        };
    }
}
