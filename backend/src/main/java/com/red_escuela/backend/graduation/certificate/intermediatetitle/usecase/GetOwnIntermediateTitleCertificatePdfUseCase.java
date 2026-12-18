package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;

public interface GetOwnIntermediateTitleCertificatePdfUseCase {

    IntermediateTitleCertificatePdf pdfOf(Long certificateId);
}
