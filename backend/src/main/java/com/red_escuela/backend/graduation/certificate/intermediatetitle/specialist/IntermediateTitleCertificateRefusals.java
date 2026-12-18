package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateAlreadyIssuedException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificatePendingPaymentsException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateRequestAlreadyOpenException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleNotEligibleException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateBlocker;
import org.springframework.stereotype.Component;

@Component
public class IntermediateTitleCertificateRefusals {

    public RuntimeException of(IntermediateTitleCertificateBlocker blocker) {
        return switch (blocker) {
            case CERTIFICATE_ALREADY_ISSUED -> new IntermediateTitleCertificateAlreadyIssuedException();
            case REQUEST_ALREADY_OPEN -> new IntermediateTitleCertificateRequestAlreadyOpenException();
            case ENROLLMENT_NOT_ACTIVE, TITLE_NOT_ELIGIBLE -> new IntermediateTitleNotEligibleException();
            case PENDING_PAYMENTS -> new IntermediateTitleCertificatePendingPaymentsException();
        };
    }
}
