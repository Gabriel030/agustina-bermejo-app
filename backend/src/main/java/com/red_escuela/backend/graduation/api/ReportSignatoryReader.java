package com.red_escuela.backend.graduation.api;

import com.red_escuela.backend.graduation.certificate.engine.DefaultInstituteLogo;
import com.red_escuela.backend.graduation.certificate.signatory.dto.SignatoryDocumentType;
import com.red_escuela.backend.graduation.certificate.signatory.entity.CertificateSignatory;
import com.red_escuela.backend.graduation.certificate.signatory.entity.CertificateSignatorySignature;
import com.red_escuela.backend.graduation.certificate.signatory.repository.CertificateSignatoryRepository;
import com.red_escuela.backend.graduation.certificate.signatory.repository.CertificateSignatorySignatureRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class ReportSignatoryReader {

    private final CertificateSignatoryRepository signatoryRepository;
    private final CertificateSignatorySignatureRepository signatureRepository;

    public ReportSignatoryReader(CertificateSignatoryRepository signatoryRepository,
                                 CertificateSignatorySignatureRepository signatureRepository) {
        this.signatoryRepository = signatoryRepository;
        this.signatureRepository = signatureRepository;
    }

    public List<ReportSignatoryView> listActive() {
        return signatoryRepository.findAll(Sort.by("id")).stream()
                .filter(ReportSignatoryReader::canSignReports)
                .map(signatory -> viewOf(signatory, null))
                .toList();
    }

    public Optional<ReportSignatoryView> findActive(Long id) {
        return signatoryRepository.findById(id)
                .filter(ReportSignatoryReader::canSignReports)
                .map(signatory -> viewOf(signatory, signatureRepository.findBySignatoryId(id)
                        .map(CertificateSignatorySignature::getContent).orElse(null)));
    }

    public byte[] instituteLogo() {
        return DefaultInstituteLogo.bytes();
    }

    private static boolean canSignReports(CertificateSignatory signatory) {
        return signatory.isActive() && signatory.allows(SignatoryDocumentType.REPORT);
    }

    private ReportSignatoryView viewOf(CertificateSignatory signatory, byte[] signaturePng) {
        return new ReportSignatoryView(signatory.getId(), signatory.getName(), signatory.getRole(), signaturePng);
    }
}
