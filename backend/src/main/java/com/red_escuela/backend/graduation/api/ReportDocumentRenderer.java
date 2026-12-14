package com.red_escuela.backend.graduation.api;

import com.red_escuela.backend.graduation.certificate.report.render.ReportPage;
import com.red_escuela.backend.graduation.certificate.report.render.ReportSigner;
import com.red_escuela.backend.graduation.certificate.template.dto.DocumentTemplateType;
import com.red_escuela.backend.graduation.certificate.template.specialist.CertificateTemplateRenderSource;
import com.red_escuela.backend.graduation.certificate.template.specialist.ReportTemplateRenderer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class ReportDocumentRenderer {

    private final CertificateTemplateRenderSource renderSource;
    private final ReportTemplateRenderer templateRenderer;

    public ReportDocumentRenderer(CertificateTemplateRenderSource renderSource, ReportTemplateRenderer templateRenderer) {
        this.renderSource = renderSource;
        this.templateRenderer = templateRenderer;
    }

    public byte[] renderPdf(ReportDocument document) {
        ReportPage page = new ReportPage(document.title(), document.filtersDescription(), document.issuedAt(),
                document.fallbackInstitutionName(), document.headers(), document.rows(),
                document.signers().stream()
                        .map(signer -> new ReportSigner(signer.name(), signer.role(), signer.signaturePng()))
                        .toList());
        return templateRenderer.render(page, renderSource.currentPublished(DocumentTemplateType.REPORT));
    }
}
