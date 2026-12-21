package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingDrafter;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReplaceCurriculumPlanMappingItemsService implements ReplaceCurriculumPlanMappingItemsUseCase {

    private final PlanMappingDrafter drafter;
    private final PlanMappingReader reader;

    public ReplaceCurriculumPlanMappingItemsService(PlanMappingDrafter drafter, PlanMappingReader reader) {
        this.drafter = drafter;
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse replaceCurriculumPlanMappingItems(ReplaceCurriculumPlanMappingItemsCommand command) {
        drafter.replaceRows(command.mappingId(), command.rows());
        return reader.get(command.mappingId());
    }
}
