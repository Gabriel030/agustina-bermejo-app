package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificateRequestReader;
import java.util.List;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListOwnIntermediateTitleCertificateRequestsService implements ListOwnIntermediateTitleCertificateRequestsUseCase {

    private final IntermediateTitleCertificateRequestReader reader;

    public ListOwnIntermediateTitleCertificateRequestsService(IntermediateTitleCertificateRequestReader reader) {
        this.reader = reader;
    }

    @Override
    public List<IntermediateTitleCertificateRequestResponse> list() {
        return reader.listOwn();
    }
}
