package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import java.util.List;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;

public interface ListIntermediateTitleCertificateRequestsUseCase {

    List<IntermediateTitleCertificateRequestResponse> list(IntermediateTitleCertificateRequestStatus status);
}
