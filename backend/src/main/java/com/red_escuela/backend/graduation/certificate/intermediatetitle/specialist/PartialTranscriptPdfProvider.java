package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.engine.CertificateCode;
import com.red_escuela.backend.graduation.certificate.exception.CertificatePdfIntegrityMismatchException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitlePartialTranscript;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.exception.PartialTranscriptNotFoundException;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.render.PartialTranscriptPdfRenderer;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitleCertificateRepository;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.repository.IntermediateTitlePartialTranscriptRepository;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDigest;
import com.red_escuela.backend.graduation.certificate.specialist.CertificateDocumentAuditRecorder;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PartialTranscriptPdfProvider {

    private static final String DOCUMENT_TYPE = "PARTIAL_TRANSCRIPT";

    private final IntermediateTitleCertificateRepository certificateRepository;
    private final IntermediateTitlePartialTranscriptRepository transcriptRepository;
    private final PartialTranscriptPdfRenderer renderer;
    private final CertificateDigest digest;
    private final CertificateDocumentAuditRecorder auditRecorder;
    private final CurrentActorFinder currentActorFinder;

    public PartialTranscriptPdfProvider(IntermediateTitleCertificateRepository certificateRepository,
                                        IntermediateTitlePartialTranscriptRepository transcriptRepository,
                                        PartialTranscriptPdfRenderer renderer, CertificateDigest digest,
                                        CertificateDocumentAuditRecorder auditRecorder, CurrentActorFinder currentActorFinder) {
        this.certificateRepository = certificateRepository;
        this.transcriptRepository = transcriptRepository;
        this.renderer = renderer;
        this.digest = digest;
        this.auditRecorder = auditRecorder;
        this.currentActorFinder = currentActorFinder;
    }

    @Transactional
    public IntermediateTitleCertificatePdf pdfOfOwn(Long certificateId) {
        IntermediateTitleCertificate certificate = certificateRepository
                .findByIdAndStudentId(certificateId, currentActorFinder.currentStudentId())
                .filter(found -> found.getStatus() == IntermediateTitleCertificateStatus.VALID)
                .orElseThrow(PartialTranscriptNotFoundException::new);
        return pdfOf(certificate);
    }

    @Transactional
    public IntermediateTitleCertificatePdf pdfOf(Long certificateId) {
        IntermediateTitleCertificate certificate = certificateRepository.findById(certificateId)
                .filter(found -> found.getStatus() == IntermediateTitleCertificateStatus.VALID)
                .orElseThrow(PartialTranscriptNotFoundException::new);
        return pdfOf(certificate);
    }

    private IntermediateTitleCertificatePdf pdfOf(IntermediateTitleCertificate certificate) {
        IntermediateTitlePartialTranscript transcript = transcriptRepository.findByCertificateId(certificate.getId())
                .orElseThrow(PartialTranscriptNotFoundException::new);
        CertificateCode code = transcript.transcriptCode();
        byte[] regenerated = renderer.render(transcript.getSnapshot(), code);
        String regeneratedSha256 = digest.sha256(regenerated);
        if (!regeneratedSha256.equals(transcript.getPdfSha256())) {
            auditRecorder.hashMismatch(DOCUMENT_TYPE, transcript.getId(), transcript.getPdfSha256(), regeneratedSha256,
                    transcript.getRenderEngineVersion());
            throw new CertificatePdfIntegrityMismatchException();
        }
        auditRecorder.downloaded(DOCUMENT_TYPE, transcript.getId(), transcript.getPdfSha256(), transcript.getRenderEngineVersion());
        return new IntermediateTitleCertificatePdf(transcript.getCode(), regenerated);
    }
}
