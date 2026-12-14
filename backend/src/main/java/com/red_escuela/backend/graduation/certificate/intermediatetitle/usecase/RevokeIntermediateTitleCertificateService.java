package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateRevoker;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeIntermediateTitleCertificateService implements RevokeIntermediateTitleCertificateUseCase {

    private final IntermediateTitleCertificateRevoker revoker;

    public RevokeIntermediateTitleCertificateService(IntermediateTitleCertificateRevoker revoker) {
        this.revoker = revoker;
    }

    @Override
    public IntermediateTitleCertificateResponse revoke(Long certificateId, String reason) {
        return revoker.revoke(certificateId, reason);
    }
}
