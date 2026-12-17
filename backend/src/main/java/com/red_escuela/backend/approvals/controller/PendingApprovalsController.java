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
    @PreAuthorize("hasAnyRole('DIRECTOR', 'SUBDIRECTOR')")
    public PendingApprovalsCountResponse pendingCount() {
        return readPendingApprovalsCountUseCase.readPendingApprovalsCount();
    }
}
