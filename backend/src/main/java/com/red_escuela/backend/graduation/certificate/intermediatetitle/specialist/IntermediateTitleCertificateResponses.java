package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.IntermediateTitleCertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateVerificationUrl;
import org.springframework.stereotype.Component;

@Component
public class IntermediateTitleCertificateResponses {

    private final CertificateVerificationUrl verificationUrl;

    public IntermediateTitleCertificateResponses(CertificateVerificationUrl verificationUrl) {
        this.verificationUrl = verificationUrl;
    }

    public IntermediateTitleCertificateRequestResponse of(IntermediateTitleCertificateRequest request) {
        return new IntermediateTitleCertificateRequestResponse(request.getId(), request.getStudentId(), request.getHolderFullName(),
                request.getProgramEnrollmentId(), request.getIntermediateTitleId(), request.getTitleName(), request.getStatus(),
                request.getChannel(), request.isPartialTranscriptRequested(), request.getRequestedAt(), request.getCertificateId(), request.getRejectionReason(),
                request.getResolvedAt());
    }

    public IntermediateTitleCertificateResponse of(IntermediateTitleCertificate certificate) {
        IntermediateTitleCertificateSnapshot snapshot = certificate.getSnapshot();
        return new IntermediateTitleCertificateResponse(certificate.getId(), certificate.getCode(), certificate.getStudentId(),
                snapshot.holderFullName(), certificate.getProgramEnrollmentId(), certificate.getIntermediateTitleId(),
                snapshot.titleName(), snapshot.resolution(), snapshot.programName(), certificate.getStatus(), snapshot.eligibleSince(),
                certificate.getIssuedAt(), certificate.getRevokedAt(), verificationUrl.of(certificate.certificateCode()));
    }
}
