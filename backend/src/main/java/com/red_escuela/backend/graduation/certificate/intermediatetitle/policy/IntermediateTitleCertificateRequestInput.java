package com.red_escuela.backend.graduation.certificate.intermediatetitle.policy;

import com.red_escuela.backend.shared.module.BillingMode;

public record IntermediateTitleCertificateRequestInput(
        boolean enrollmentAllowsRequests,
        boolean titleEligible,
        boolean hasValidCertificate,
        boolean hasOpenRequest,
        boolean initiatedByStudent,
        BillingMode billingMode,
        boolean hasOverdueDebt) {
}
