package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateApprover;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApproveIntermediateTitleCertificateRequestService implements ApproveIntermediateTitleCertificateRequestUseCase {

    private final IntermediateTitleCertificateApprover approver;

    public ApproveIntermediateTitleCertificateRequestService(IntermediateTitleCertificateApprover approver) {
        this.approver = approver;
    }

    @Override
    public IntermediateTitleCertificateResponse approve(Long requestId) {
        return approver.approve(requestId);
    }
}
