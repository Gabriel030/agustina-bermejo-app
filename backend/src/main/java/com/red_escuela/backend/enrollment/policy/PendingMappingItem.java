package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;

public record PendingMappingItem(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind,
                                 Boolean approvalTransfer, boolean carryRegularity, PlanMappingMergeRule mergeRule) {

    public boolean transfersApproval() {
        return approvalTransfer != null ? approvalTransfer : kind.carriesApproval();
    }
}
