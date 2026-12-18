package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;

public interface ApproveIntermediateTitleCertificateRequestUseCase {

    IntermediateTitleCertificateResponse approve(Long requestId);
}
