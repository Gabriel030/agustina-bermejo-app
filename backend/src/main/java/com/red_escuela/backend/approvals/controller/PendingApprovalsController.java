package com.red_escuela.backend.approvals.controller;

import com.red_escuela.backend.approvals.dto.PendingApprovalsCountResponse;
import com.red_escuela.backend.approvals.usecase.ReadPendingApprovalsCountUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PendingApprovalsController {

    private final ReadPendingApprovalsCountUseCase readPendingApprovalsCountUseCase;

    public PendingApprovalsController(ReadPendingApprovalsCountUseCase readPendingApprovalsCountUseCase) {
        this.readPendingApprovalsCountUseCase = readPendingApprovalsCountUseCase;
    }

    @GetMapping("/approvals/pending-count")
    @PreAuthorize("@permissionGate.allows(authentication, 'graduation.approve_request')"
            + " or @permissionGate.allows(authentication, 'academicstructure.review_offering_cycle')"
            + " or @permissionGate.allows(authentication, 'evaluation.review_section_evaluation_config')"
            + " or @permissionGate.allows(authentication, 'enrollment.decide_director_approval_request')"
            + " or @permissionGate.allows(authentication, 'evaluation.authorize_grade_publication')"
            + " or @permissionGate.allows(authentication, 'billing.decide_authorization_request')")
    public PendingApprovalsCountResponse pendingCount() {
        return readPendingApprovalsCountUseCase.readPendingApprovalsCount();
    }
}
