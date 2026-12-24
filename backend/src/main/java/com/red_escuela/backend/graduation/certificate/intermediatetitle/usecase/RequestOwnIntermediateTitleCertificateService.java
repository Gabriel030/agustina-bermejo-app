package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateRequester;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestOwnIntermediateTitleCertificateService implements RequestOwnIntermediateTitleCertificateUseCase {

    private final IntermediateTitleCertificateRequester requester;

    public RequestOwnIntermediateTitleCertificateService(IntermediateTitleCertificateRequester requester) {
        this.requester = requester;
    }

    @Override
    public IntermediateTitleCertificateRequestResponse request(RequestIntermediateTitleCertificateCommand command) {
        return requester.requestOwn(command.enrollmentId(), command.titleId(), command.includePartialTranscript());
    }
}
