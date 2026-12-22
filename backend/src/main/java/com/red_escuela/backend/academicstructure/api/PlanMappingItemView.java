package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;

public record PlanMappingItemView(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind,
                                  Boolean approvalTransfer, boolean carryRegularity, PlanMappingMergeRule mergeRule) {
}
