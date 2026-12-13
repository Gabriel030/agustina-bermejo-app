package com.red_escuela.backend.graduation.certificate.report.render;

import java.util.List;

public record ReportPage(String title, String filtersDescription, String issuedAt, String fallbackInstitutionName,
                         List<String> headers, List<List<String>> rows, List<ReportSigner> signers) {

    public ReportPage {
        signers = signers == null ? List.of() : List.copyOf(signers);
    }
}
