package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ReplaceCurriculumPlanMappingItemsRequest(@NotNull List<@Valid @NotNull CurriculumPlanMappingItemRequest> items) {

    public List<PlanMappingRow> toRows() {
        return items.stream().map(CurriculumPlanMappingItemRequest::toRow).toList();
    }
}
