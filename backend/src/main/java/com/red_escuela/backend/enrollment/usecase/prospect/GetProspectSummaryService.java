package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectSummaryResponse;
import com.red_escuela.backend.enrollment.service.ProspectSummaryReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProspectSummaryService implements GetProspectSummaryUseCase {

    private final ProspectSummaryReader prospectSummaryReader;

    public GetProspectSummaryService(ProspectSummaryReader prospectSummaryReader) {
        this.prospectSummaryReader = prospectSummaryReader;
    }

    @Override
    public ProspectSummaryResponse getProspectSummary() {
        return prospectSummaryReader.summary();
    }
}
