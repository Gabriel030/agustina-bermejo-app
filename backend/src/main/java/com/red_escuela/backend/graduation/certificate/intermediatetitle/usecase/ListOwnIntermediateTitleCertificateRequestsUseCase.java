package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

import java.util.List;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;

public interface ListOwnIntermediateTitleCertificateRequestsUseCase {

    List<IntermediateTitleCertificateRequestResponse> list();
}
