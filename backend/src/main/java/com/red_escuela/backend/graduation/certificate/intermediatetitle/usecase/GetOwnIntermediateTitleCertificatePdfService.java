package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.IntermediateTitleCertificatePdfProvider;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetOwnIntermediateTitleCertificatePdfService implements GetOwnIntermediateTitleCertificatePdfUseCase {

    private final IntermediateTitleCertificatePdfProvider provider;

    public GetOwnIntermediateTitleCertificatePdfService(IntermediateTitleCertificatePdfProvider provider) {
        this.provider = provider;
    }

    @Override
    public IntermediateTitleCertificatePdf pdfOf(Long certificateId) {
        return provider.pdfOfOwn(certificateId);
    }
}
