package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateRejecter;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RejectIntermediateTitleCertificateRequestService implements RejectIntermediateTitleCertificateRequestUseCase {

    private final IntermediateTitleCertificateRejecter rejecter;

    public RejectIntermediateTitleCertificateRequestService(IntermediateTitleCertificateRejecter rejecter) {
        this.rejecter = rejecter;
    }

    @Override
    public IntermediateTitleCertificateRequestResponse reject(Long requestId, String reason) {
        return rejecter.reject(requestId, reason);
    }
}
