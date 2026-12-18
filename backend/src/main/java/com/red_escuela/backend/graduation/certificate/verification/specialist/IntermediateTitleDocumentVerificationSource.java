package com.red_escuela.backend.graduation.certificate.verification.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.dto.CertificateDocumentType;
import com.red_escuela.backend.graduation.certificate.dto.DocumentValidityStatus;
import com.red_escuela.backend.graduation.certificate.verification.dto.PublicDocumentVerificationResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class IntermediateTitleDocumentVerificationSource implements DocumentVerificationSource {

    private final IntermediateTitleCertificateRepository repository;

    public IntermediateTitleDocumentVerificationSource(IntermediateTitleCertificateRepository repository) {
        this.repository = repository;
    }

    @Override
    public CertificateDocumentType type() {
        return CertificateDocumentType.INTERMEDIATE_TITLE_CERTIFICATE;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublicDocumentVerificationResponse> find(Long sourceId, LocalDateTime now) {
        return repository.findById(sourceId).map(this::responseOf);
    }

    private PublicDocumentVerificationResponse responseOf(IntermediateTitleCertificate certificate) {
        boolean revoked = certificate.getStatus() == IntermediateTitleCertificateStatus.REVOKED;
        return new PublicDocumentVerificationResponse(
                type(),
                revoked ? DocumentValidityStatus.REVOKED : DocumentValidityStatus.VALID,
                certificate.getSnapshot().holderFullName(),
                DocumentMasker.mask(certificate.getSnapshot().documentNumber()),
                certificate.getIssuedAt(),
                null,
                revoked ? certificate.getRevokedAt() : null,
                null,
                certificate.getRegistryNumber());
    }
}
