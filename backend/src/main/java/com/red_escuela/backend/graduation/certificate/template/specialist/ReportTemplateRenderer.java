package com.red_escuela.backend.graduation.certificate.template.specialist;

import com.red_escuela.backend.graduation.api.ReportDocument;
import com.red_escuela.backend.graduation.api.ReportSignatoryView;
import com.red_escuela.backend.graduation.certificate.engine.CertificateAssets;
import com.red_escuela.backend.graduation.certificate.report.render.ReportPdfRenderer;
import com.red_escuela.backend.graduation.certificate.template.dto.CertificateTemplateContent;
import com.red_escuela.backend.graduation.certificate.template.dto.CertificateTemplateSigner;
import com.red_escuela.backend.graduation.certificate.template.entity.CertificateTemplateVersion;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ReportTemplateRenderer {

    private final ReportPdfRenderer renderer;
    private final CertificateTemplateRenderSource renderSource;

    public ReportTemplateRenderer(ReportPdfRenderer renderer, CertificateTemplateRenderSource renderSource) {
        this.renderer = renderer;
        this.renderSource = renderSource;
    }

    public byte[] render(ReportDocument document, CertificateTemplateVersion version) {
        CertificateAssets assets = renderSource.assetsOf(version, null);
        ReportDocument resolved = document.signers().isEmpty()
                ? withSigners(document, templateSigners(version.content(), assets))
                : document;
        return renderer.render(resolved, assets);
    }

    private ReportDocument withSigners(ReportDocument document, List<ReportSignatoryView> signers) {
        return new ReportDocument(document.title(), document.filtersDescription(), document.issuedAt(),
                document.fallbackInstitutionName(), document.headers(), document.rows(), signers);
    }

    private List<ReportSignatoryView> templateSigners(CertificateTemplateContent content, CertificateAssets assets) {
        List<ReportSignatoryView> signers = new ArrayList<>();
        addSigner(signers, content.firstSigner(), assets, 0);
        addSigner(signers, content.secondSigner(), assets, 1);
        return signers;
    }

    private void addSigner(List<ReportSignatoryView> signers, CertificateTemplateSigner signer, CertificateAssets assets, int index) {
        if (signer == null || signer.name() == null || signer.name().isBlank()) {
            return;
        }
        byte[] signature = index < assets.signatureImages().size() ? assets.signatureImages().get(index) : null;
        signers.add(new ReportSignatoryView(null, signer.name(), signer.role() == null ? "" : signer.role(), signature));
    }
}
