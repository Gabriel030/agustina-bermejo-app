package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateRequestNotFoundException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateRequestNotPendingException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRequestRepository;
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
public class IntermediateTitleCertificateRejecter {

    private final IntermediateTitleCertificateRequestRepository requestRepository;
    private final IntermediateTitleCertificateResponses responses;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public IntermediateTitleCertificateRejecter(IntermediateTitleCertificateRequestRepository requestRepository,
                                                IntermediateTitleCertificateResponses responses, CurrentActorFinder currentActorFinder,
                                                AuditTrail auditTrail, Clock clock) {
        this.requestRepository = requestRepository;
        this.responses = responses;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public IntermediateTitleCertificateRequestResponse reject(Long requestId, String rawReason) {
        IntermediateTitleCertificateRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(IntermediateTitleCertificateRequestNotFoundException::new);
        if (!request.isPending()) {
            throw new IntermediateTitleCertificateRequestNotPendingException();
        }
        String reason = rawReason.strip();
        request.reject(reason, currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        IntermediateTitleCertificateRequest saved = requestRepository.saveAndFlush(request);
        auditTrail.record(new AuditRecord(AuditAction.INTERMEDIATE_TITLE_CERT_REJECTED,
                AuditEntityType.INTERMEDIATE_TITLE_CERTIFICATE_REQUEST, saved.getId(), "PENDING", "REJECTED", reason));
        return responses.of(saved);
    }
}
