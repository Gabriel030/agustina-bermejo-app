package com.red_escuela.backend.graduation.api;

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
        return templateRenderer.render(document, renderSource.currentPublished(DocumentTemplateType.REPORT));
    }
}
