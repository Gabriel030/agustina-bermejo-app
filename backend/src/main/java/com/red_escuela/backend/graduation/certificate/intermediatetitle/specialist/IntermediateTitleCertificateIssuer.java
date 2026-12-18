package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.IntermediateTitleCertificateSnapshot;
import com.red_escuela.backend.academicstructure.api.IntermediateTitleView;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.graduation.certificate.dto.CertificateDocumentType;
import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.engine.CertificatePdfRenderer;
import com.red_escuela.backend.graduation.certificate.engine.CertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.source.GraduationSnapshotFactory;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDigest;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateVerificationUrl;
import com.red_escuela.backend.graduation.certificate.specialist.VerifiableDocumentRegistry;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class IntermediateTitleCertificateIssuer {

    private static final int CODE_ATTEMPTS = 3;

    private final GraduationSnapshotFactory holderFactory;
    private final IntermediateTitleCertificateTemplate template;
    private final CertificatePdfRenderer renderer;
    private final CertificateVerificationUrl verificationUrl;
    private final CertificateDigest digest;
    private final IntermediateTitleCertificateRepository repository;
    private final VerifiableDocumentRegistry verifiableDocumentRegistry;
    private final AuditTrail auditTrail;
    private final SecureRandom random = new SecureRandom();

    public IntermediateTitleCertificateIssuer(GraduationSnapshotFactory holderFactory, IntermediateTitleCertificateTemplate template,
                                              CertificatePdfRenderer renderer, CertificateVerificationUrl verificationUrl,
                                              CertificateDigest digest, IntermediateTitleCertificateRepository repository,
                                              VerifiableDocumentRegistry verifiableDocumentRegistry, AuditTrail auditTrail) {
        this.holderFactory = holderFactory;
        this.template = template;
        this.renderer = renderer;
        this.verificationUrl = verificationUrl;
        this.digest = digest;
        this.repository = repository;
        this.verifiableDocumentRegistry = verifiableDocumentRegistry;
        this.auditTrail = auditTrail;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public IntermediateTitleCertificate issue(IntermediateTitleCertificateRequest request, ProgramEnrollment enrollment,
                                              IntermediateTitleView title, LocalDate eligibleSince, Long issuedById,
                                              LocalDateTime now) {
        IntermediateTitleCertificateSnapshot snapshot = snapshotOf(enrollment, title, eligibleSince, now.toLocalDate());
        CertificateCode code = newUniqueCode();
        byte[] pdf = renderer.render(template.definitionFor(snapshot), template.engineSnapshotOf(snapshot), code, verificationUrl.of(code));
        IntermediateTitleCertificate saved = repository.saveAndFlush(IntermediateTitleCertificate.createValid(request, code, snapshot,
                digest.sha256(pdf), CertificatePdfRenderer.ENGINE_VERSION, now, issuedById));
        verifiableDocumentRegistry.register(CertificateDocumentType.INTERMEDIATE_TITLE_CERTIFICATE, saved.getId(), code);
        auditTrail.record(new AuditRecord(AuditAction.INTERMEDIATE_TITLE_CERT_ISSUED, AuditEntityType.CERTIFICATE_DOCUMENT, saved.getId(),
                null, saved.getPdfSha256(), "requestId=" + request.getId() + ";titleId=" + title.id()
                + ";engineVersion=" + saved.getRenderEngineVersion()));
        return saved;
    }

    private IntermediateTitleCertificateSnapshot snapshotOf(ProgramEnrollment enrollment, IntermediateTitleView title,
                                                            LocalDate eligibleSince, LocalDate issuedOn) {
        String programName = enrollment.getProgram().getName();
        CertificateSnapshot holder = holderFactory.create(enrollment.getStudent(), "la carrera", programName, null, null, issuedOn);
        return new IntermediateTitleCertificateSnapshot(holder.holderFullName(), holder.documentTypeLabel(), holder.documentNumber(),
                programName, holder.institutionName(), title.id(), title.name(), title.resolution(), eligibleSince, issuedOn,
                holder.signatories(), IntermediateTitleCertificateTemplate.TEMPLATE_REF);
    }

    private CertificateCode newUniqueCode() {
        for (int attempt = 0; attempt < CODE_ATTEMPTS; attempt++) {
            CertificateCode candidate = CertificateCode.generate(random);
            if (!repository.existsByCode(candidate.value())) {
                return candidate;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de certificado único");
    }
}
