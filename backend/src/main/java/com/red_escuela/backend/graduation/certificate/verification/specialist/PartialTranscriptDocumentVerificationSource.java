package com.red_escuela.backend.graduation.certificate.verification.specialist;

import com.red_escuela.backend.graduation.certificate.dto.CertificateDocumentType;
import com.red_escuela.backend.graduation.certificate.dto.DocumentValidityStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitlePartialTranscript;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitlePartialTranscriptRepository;
import com.red_escuela.backend.graduation.certificate.verification.dto.PublicDocumentVerificationResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class PartialTranscriptDocumentVerificationSource implements DocumentVerificationSource {

    private final IntermediateTitlePartialTranscriptRepository transcriptRepository;
    private final IntermediateTitleCertificateRepository certificateRepository;

    public PartialTranscriptDocumentVerificationSource(IntermediateTitlePartialTranscriptRepository transcriptRepository,
                                                       IntermediateTitleCertificateRepository certificateRepository) {
        this.transcriptRepository = transcriptRepository;
        this.certificateRepository = certificateRepository;
    }

    @Override
    public CertificateDocumentType type() {
        return CertificateDocumentType.PARTIAL_TRANSCRIPT;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublicDocumentVerificationResponse> find(Long sourceId, LocalDateTime now) {
        return transcriptRepository.findById(sourceId)
                .flatMap(transcript -> certificateRepository.findById(transcript.getCertificateId())
                        .map(certificate -> responseOf(transcript, certificate)));
    }

    private PublicDocumentVerificationResponse responseOf(IntermediateTitlePartialTranscript transcript,
                                                          IntermediateTitleCertificate certificate) {
        boolean revoked = certificate.getStatus() == IntermediateTitleCertificateStatus.REVOKED;
        return new PublicDocumentVerificationResponse(
                type(),
                revoked ? DocumentValidityStatus.REVOKED : DocumentValidityStatus.VALID,
                transcript.getSnapshot().holderFullName(),
                DocumentMasker.mask(transcript.getSnapshot().documentNumber()),
                transcript.getIssuedAt(),
                null,
                revoked ? certificate.getRevokedAt() : null,
                null,
                certificate.getRegistryNumber());
    }
}
