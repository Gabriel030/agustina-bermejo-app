package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.academicstructure.api.IntermediateTitleView;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.graduation.certificate.dto.CertificateDocumentType;
import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitlePartialTranscript;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.render.PartialTranscriptPdfRenderer;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitlePartialTranscriptRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.PartialTranscriptSnapshot;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDigest;
import com.red_escuela.backend.graduation.certificate.specialist.VerifiableDocumentRegistry;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class PartialTranscriptIssuer {

    private static final int CODE_ATTEMPTS = 3;

    private final PartialTranscriptSnapshotFactory snapshotFactory;
    private final PartialTranscriptPdfRenderer renderer;
    private final CertificateDigest digest;
    private final IntermediateTitlePartialTranscriptRepository repository;
    private final VerifiableDocumentRegistry verifiableDocumentRegistry;
    private final AuditTrail auditTrail;
    private final SecureRandom random = new SecureRandom();

    public PartialTranscriptIssuer(PartialTranscriptSnapshotFactory snapshotFactory, PartialTranscriptPdfRenderer renderer,
                                   CertificateDigest digest, IntermediateTitlePartialTranscriptRepository repository,
                                   VerifiableDocumentRegistry verifiableDocumentRegistry, AuditTrail auditTrail) {
        this.snapshotFactory = snapshotFactory;
        this.renderer = renderer;
        this.digest = digest;
        this.repository = repository;
        this.verifiableDocumentRegistry = verifiableDocumentRegistry;
        this.auditTrail = auditTrail;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public IntermediateTitlePartialTranscript issue(IntermediateTitleCertificate certificate, ProgramEnrollment enrollment,
                                                    IntermediateTitleView title, Long issuedById, LocalDateTime now) {
        PartialTranscriptSnapshot snapshot = snapshotFactory.create(enrollment, title, now.toLocalDate());
        CertificateCode code = newUniqueCode();
        byte[] pdf = renderer.render(snapshot, code);
        IntermediateTitlePartialTranscript saved = repository.saveAndFlush(IntermediateTitlePartialTranscript.create(certificate.getId(),
                code, snapshot, digest.sha256(pdf), PartialTranscriptPdfRenderer.ENGINE_VERSION, now, issuedById));
        verifiableDocumentRegistry.register(CertificateDocumentType.PARTIAL_TRANSCRIPT, saved.getId(), code);
        auditTrail.record(new AuditRecord(AuditAction.PARTIAL_TRANSCRIPT_ISSUED, AuditEntityType.CERTIFICATE_DOCUMENT, saved.getId(),
                null, saved.getPdfSha256(), "certificateId=" + certificate.getId() + ";titleId=" + title.id()
                + ";engineVersion=" + saved.getRenderEngineVersion()));
        return saved;
    }

    private CertificateCode newUniqueCode() {
        for (int attempt = 0; attempt < CODE_ATTEMPTS; attempt++) {
            CertificateCode candidate = CertificateCode.generate(random);
            if (!repository.existsByCode(candidate.value())) {
                return candidate;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de analítico parcial único");
    }
}
