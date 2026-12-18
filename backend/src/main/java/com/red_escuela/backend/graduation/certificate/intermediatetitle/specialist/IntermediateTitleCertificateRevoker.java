package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateNotFoundException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateNotRevocableException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class IntermediateTitleCertificateRevoker {

    private final IntermediateTitleCertificateRepository repository;
    private final IntermediateTitleCertificateResponses responses;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public IntermediateTitleCertificateRevoker(IntermediateTitleCertificateRepository repository,
                                               IntermediateTitleCertificateResponses responses, CurrentActorFinder currentActorFinder,
                                               AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.responses = responses;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public IntermediateTitleCertificateResponse revoke(Long certificateId, String rawReason) {
        IntermediateTitleCertificate certificate = repository.findByIdForUpdate(certificateId)
                .orElseThrow(IntermediateTitleCertificateNotFoundException::new);
        if (!certificate.isRevocable()) {
            throw new IntermediateTitleCertificateNotRevocableException();
        }
        String reason = rawReason.strip();
        certificate.revoke(reason, currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        IntermediateTitleCertificate saved = repository.saveAndFlush(certificate);
        auditTrail.record(new AuditRecord(AuditAction.INTERMEDIATE_TITLE_CERT_REVOKED, AuditEntityType.CERTIFICATE_DOCUMENT,
                saved.getId(), "VALID", "REVOKED", reason));
        return responses.of(saved);
    }
}
