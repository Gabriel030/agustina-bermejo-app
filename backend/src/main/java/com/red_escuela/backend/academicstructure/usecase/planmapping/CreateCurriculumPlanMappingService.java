package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingDrafter;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateCurriculumPlanMappingService implements CreateCurriculumPlanMappingUseCase {

    private final PlanMappingDrafter drafter;
    private final PlanMappingReader reader;

    public CreateCurriculumPlanMappingService(PlanMappingDrafter drafter, PlanMappingReader reader) {
        this.drafter = drafter;
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse createCurriculumPlanMapping(CreateCurriculumPlanMappingCommand command) {
        Long mappingId = drafter.draft(command.fromPlanId(), command.toPlanId());
        return reader.get(mappingId);
    }
}
