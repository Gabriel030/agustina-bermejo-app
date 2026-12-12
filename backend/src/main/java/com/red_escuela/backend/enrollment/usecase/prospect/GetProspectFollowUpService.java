package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.service.ProspectFollowUpReader;
import com.red_escuela.backend.enrollment.service.ProspectService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProspectFollowUpService implements GetProspectFollowUpUseCase {

    private final ProspectService prospectService;
    private final ProspectFollowUpReader prospectFollowUpReader;

    public GetProspectFollowUpService(ProspectService prospectService, ProspectFollowUpReader prospectFollowUpReader) {
        this.prospectService = prospectService;
        this.prospectFollowUpReader = prospectFollowUpReader;
    }

    @Override
    public ProspectFollowUpResponse getProspectFollowUp(Long studentId) {
        prospectService.requireProspect(studentId);
        return prospectFollowUpReader.find(studentId);
    }
}
