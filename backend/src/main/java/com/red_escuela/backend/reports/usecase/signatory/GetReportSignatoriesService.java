package com.red_escuela.backend.reports.usecase.signatory;

import com.red_escuela.backend.graduation.api.ReportSignatoryReader;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.dto.ReportSignatoriesResponse;
import com.red_escuela.backend.reports.specialist.ReportSignatoryResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetReportSignatoriesService implements GetReportSignatoriesUseCase {

    private final ReportSignatoryResolver signatoryResolver;
    private final ReportSignatoryReader signatoryReader;

    public GetReportSignatoriesService(ReportSignatoryResolver signatoryResolver, ReportSignatoryReader signatoryReader) {
        this.signatoryResolver = signatoryResolver;
        this.signatoryReader = signatoryReader;
    }

    @Override
    public ReportSignatoriesResponse getReportSignatories(ReportType type) {
        return ReportSignatoriesResponse.of(type, signatoryResolver.isConfigured(type), signatoryResolver.resolve(type),
                signatoryReader.listActive());
    }
}
