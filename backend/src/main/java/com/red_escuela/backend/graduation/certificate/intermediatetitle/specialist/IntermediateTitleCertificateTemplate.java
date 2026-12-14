package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot.IntermediateTitleCertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.engine.CertificateSnapshot;
import com.red_escuela.backend.graduation.certificate.engine.CertificateTemplateDefinition;
import com.red_escuela.backend.graduation.certificate.engine.PageFormat;
import com.red_escuela.backend.graduation.certificate.engine.Rect;
import org.springframework.stereotype.Component;

@Component
public class IntermediateTitleCertificateTemplate {

    public static final String TEMPLATE_REF = "INTERMEDIATE_TITLE_BUILT_IN_V1";
    public static final String HEADLINE = "CERTIFICADO DE TÍTULO INTERMEDIO";

    public CertificateSnapshot engineSnapshotOf(IntermediateTitleCertificateSnapshot snapshot) {
        return new CertificateSnapshot(snapshot.holderFullName(), snapshot.documentTypeLabel(), snapshot.documentNumber(),
                "título intermedio", snapshot.titleName(), null, null,
                snapshot.eligibleSince() == null ? snapshot.issuedOn() : snapshot.eligibleSince(), snapshot.issuedOn(),
                snapshot.institutionName(), snapshot.signatories(), TEMPLATE_REF, null);
    }

    public CertificateTemplateDefinition definitionFor(IntermediateTitleCertificateSnapshot snapshot) {
        String resolution = snapshot.resolution() == null ? "" : " (" + escape(snapshot.resolution()) + ")";
        String body = "Se certifica que {holder}, {documentType} {documentNumber}, alumno/a de la carrera "
                + escape(snapshot.programName()) + ", ha cumplido con los requisitos académicos del {titleKind} {titleName}"
                + resolution + " de " + escape(snapshot.institutionName()) + ", con fecha {graduationDate}.";
        return new CertificateTemplateDefinition(TEMPLATE_REF, PageFormat.A4_LANDSCAPE, HEADLINE, body,
                new Rect(100, 150, 642, 280), new Rect(690, 60, 90, 90), new Rect(430, 60, 250, 40), new Rect(100, 60, 260, 80));
    }

    private static String escape(String text) {
        return text.replace('{', '(').replace('}', ')');
    }
}
