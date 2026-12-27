package com.red_escuela.backend.graduation.certificate.regular.usecase;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;

import java.util.Optional;

public interface GetOwnCertificateExceptionUseCase {

    Optional<CertificateExceptionResponse> latestOf(Long enrollmentId);
}
