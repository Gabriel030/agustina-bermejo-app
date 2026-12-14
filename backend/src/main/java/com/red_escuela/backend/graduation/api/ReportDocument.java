package com.red_escuela.backend.graduation.api;

import java.util.List;

public record ReportDocument(String title, String filtersDescription, String issuedAt, String fallbackInstitutionName,
                             List<String> headers, List<List<String>> rows, List<ReportSignatoryView> signers) {

    public ReportDocument {
        signers = signers == null ? List.of() : List.copyOf(signers);
    }
}
