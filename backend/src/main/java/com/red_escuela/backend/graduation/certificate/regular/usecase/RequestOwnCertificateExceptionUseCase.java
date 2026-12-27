package com.red_escuela.backend.graduation.certificate.regular.usecase;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.RequestOwnCertificateExceptionRequest;

public interface RequestOwnCertificateExceptionUseCase {

    CertificateExceptionResponse request(RequestOwnCertificateExceptionRequest request);
}
