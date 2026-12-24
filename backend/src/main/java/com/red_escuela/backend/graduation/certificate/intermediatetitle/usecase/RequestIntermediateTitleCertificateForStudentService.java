package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateRequester;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestIntermediateTitleCertificateForStudentService implements RequestIntermediateTitleCertificateForStudentUseCase {

    private final IntermediateTitleCertificateRequester requester;

    public RequestIntermediateTitleCertificateForStudentService(IntermediateTitleCertificateRequester requester) {
        this.requester = requester;
    }

    @Override
    public IntermediateTitleCertificateRequestResponse request(RequestIntermediateTitleCertificateCommand command) {
        return requester.requestOnBehalfOfStudent(command.enrollmentId(), command.titleId(), command.includePartialTranscript());
    }
}
