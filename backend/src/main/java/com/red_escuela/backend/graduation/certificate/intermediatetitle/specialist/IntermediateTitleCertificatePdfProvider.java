package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.IntermediateTitleCertificateNotFoundException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.engine.CertificatePdfRenderer;
import com.red_escuela.backend.graduation.certificate.exception.CertificatePdfIntegrityMismatchException;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDigest;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDocumentAuditRecorder;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateVerificationUrl;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IntermediateTitleCertificatePdfProvider {

    private static final String DOCUMENT_TYPE = "INTERMEDIATE_TITLE_CERTIFICATE";

    private final IntermediateTitleCertificateRepository repository;
    private final IntermediateTitleCertificateTemplate template;
    private final CertificatePdfRenderer renderer;
    private final CertificateVerificationUrl verificationUrl;
    private final CertificateDigest digest;
    private final CertificateDocumentAuditRecorder auditRecorder;
    private final CurrentActorFinder currentActorFinder;

    public IntermediateTitleCertificatePdfProvider(IntermediateTitleCertificateRepository repository,
                                                   IntermediateTitleCertificateTemplate template, CertificatePdfRenderer renderer,
                                                   CertificateVerificationUrl verificationUrl, CertificateDigest digest,
                                                   CertificateDocumentAuditRecorder auditRecorder, CurrentActorFinder currentActorFinder) {
        this.repository = repository;
        this.template = template;
        this.renderer = renderer;
        this.verificationUrl = verificationUrl;
        this.digest = digest;
        this.auditRecorder = auditRecorder;
        this.currentActorFinder = currentActorFinder;
    }

    @Transactional
    public IntermediateTitleCertificatePdf pdfOfOwn(Long id) {
        IntermediateTitleCertificate certificate = repository.findByIdAndStudentId(id, currentActorFinder.currentStudentId())
                .filter(found -> found.getStatus() == IntermediateTitleCertificateStatus.VALID)
                .orElseThrow(IntermediateTitleCertificateNotFoundException::new);
        return pdfOf(certificate);
    }

    @Transactional
    public IntermediateTitleCertificatePdf pdfOf(Long id) {
        IntermediateTitleCertificate certificate = repository.findById(id)
                .filter(found -> found.getStatus() == IntermediateTitleCertificateStatus.VALID)
                .orElseThrow(IntermediateTitleCertificateNotFoundException::new);
        return pdfOf(certificate);
    }

    private IntermediateTitleCertificatePdf pdfOf(IntermediateTitleCertificate certificate) {
        CertificateCode code = certificate.certificateCode();
        byte[] regenerated = renderer.render(template.definitionFor(certificate.getSnapshot()),
                template.engineSnapshotOf(certificate.getSnapshot()), code, verificationUrl.of(code));
        String regeneratedSha256 = digest.sha256(regenerated);
        if (!regeneratedSha256.equals(certificate.getPdfSha256())) {
            auditRecorder.hashMismatch(DOCUMENT_TYPE, certificate.getId(), certificate.getPdfSha256(), regeneratedSha256,
                    certificate.getRenderEngineVersion());
            throw new CertificatePdfIntegrityMismatchException();
        }
        auditRecorder.downloaded(DOCUMENT_TYPE, certificate.getId(), certificate.getPdfSha256(), certificate.getRenderEngineVersion());
        return new IntermediateTitleCertificatePdf(certificate.getCode(), regenerated);
    }
}
