package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;

public interface RevokeIntermediateTitleCertificateUseCase {

    IntermediateTitleCertificateResponse revoke(Long certificateId, String reason);
}
