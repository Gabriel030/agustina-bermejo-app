package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateRequestReader;
import java.util.List;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListIntermediateTitleCertificateRequestsService implements ListIntermediateTitleCertificateRequestsUseCase {

    private final IntermediateTitleCertificateRequestReader reader;

    public ListIntermediateTitleCertificateRequestsService(IntermediateTitleCertificateRequestReader reader) {
        this.reader = reader;
    }

    @Override
    public List<IntermediateTitleCertificateRequestResponse> list(IntermediateTitleCertificateRequestStatus status) {
        return reader.list(status);
    }
}
