package com.red_escuela.backend.graduation.certificate.regular.usecase;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.specialist.OwnCertificateExceptionReader;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import com.red_escuela.backend.shared.UseCase;

import java.util.Optional;

@UseCase
public class GetOwnCertificateExceptionService implements GetOwnCertificateExceptionUseCase {

    private final OwnCertificateExceptionReader reader;
    private final CurrentStudentService currentStudentService;

    public GetOwnCertificateExceptionService(OwnCertificateExceptionReader reader, CurrentStudentService currentStudentService) {
        this.reader = reader;
        this.currentStudentService = currentStudentService;
    }

    @Override
    public Optional<CertificateExceptionResponse> latestOf(Long enrollmentId) {
        return reader.latestOf(enrollmentId, currentStudentService.resolveCurrentStudent().getId());
    }
}
