package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist.PartialTranscriptPdfProvider;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetOwnPartialTranscriptPdfService implements GetOwnPartialTranscriptPdfUseCase {

    private final PartialTranscriptPdfProvider provider;

    public GetOwnPartialTranscriptPdfService(PartialTranscriptPdfProvider provider) {
        this.provider = provider;
    }

    @Override
    public IntermediateTitleCertificatePdf pdfOf(Long certificateId) {
        return provider.pdfOfOwn(certificateId);
    }
}
