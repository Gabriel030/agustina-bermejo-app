package com.red_escuela.backend.reports.dto;

import com.red_escuela.backend.graduation.api.ReportSignatoryView;
import com.red_escuela.backend.reports.domain.ReportType;

import java.util.List;

public record ReportSignatoriesResponse(ReportType reportType, boolean configured, List<Signatory> signers,
                                        List<Signatory> candidates) {

    public record Signatory(Long id, String name, String role, boolean hasSignature) {

        static Signatory from(ReportSignatoryView view) {
            return new Signatory(view.id(), view.name(), view.role(), view.signaturePng() != null);
        }
    }

    public static ReportSignatoriesResponse of(ReportType type, boolean configured, List<ReportSignatoryView> signers,
                                               List<ReportSignatoryView> candidates) {
        return new ReportSignatoriesResponse(type, configured,
                signers.stream().map(Signatory::from).toList(), candidates.stream().map(Signatory::from).toList());
    }
}
