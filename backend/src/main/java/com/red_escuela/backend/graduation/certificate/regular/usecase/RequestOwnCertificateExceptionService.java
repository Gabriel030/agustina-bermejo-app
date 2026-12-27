package com.red_escuela.backend.graduation.certificate.regular.usecase;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.RequestOwnCertificateExceptionRequest;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularityKind;
import com.red_escuela.backend.graduation.certificate.regular.specialist.CertificateExceptionRequester;
import com.red_escuela.backend.graduation.certificate.regular.specialist.RequestCertificateExceptionCommand;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestOwnCertificateExceptionService implements RequestOwnCertificateExceptionUseCase {

    private final CertificateExceptionRequester specialist;
    private final CurrentStudentService currentStudentService;

    public RequestOwnCertificateExceptionService(CertificateExceptionRequester specialist, CurrentStudentService currentStudentService) {
        this.specialist = specialist;
        this.currentStudentService = currentStudentService;
    }

    @Override
    public CertificateExceptionResponse request(RequestOwnCertificateExceptionRequest request) {
        Long studentId = currentStudentService.resolveCurrentStudent().getId();
        return specialist.requestOwn(new RequestCertificateExceptionCommand(RegularityKind.PROGRAM, request.enrollmentId(),
                request.organismKind(), request.organismReference(), request.reason()), studentId);
    }
}
