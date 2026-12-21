package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import java.util.List;

public record ReplaceCurriculumPlanMappingItemsCommand(Long mappingId, List<PlanMappingRow> rows) {
}
