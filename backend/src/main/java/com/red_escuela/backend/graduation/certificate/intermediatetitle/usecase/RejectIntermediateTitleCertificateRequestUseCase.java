package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;

public interface RejectIntermediateTitleCertificateRequestUseCase {

    IntermediateTitleCertificateRequestResponse reject(Long requestId, String reason);
}
