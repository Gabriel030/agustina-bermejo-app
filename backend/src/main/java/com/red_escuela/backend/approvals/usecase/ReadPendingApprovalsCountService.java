package com.red_escuela.backend.approvals.usecase;

import com.red_escuela.backend.approvals.dto.PendingApprovalsCountResponse;
import com.red_escuela.backend.approvals.specialist.PendingApprovalsCounter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadPendingApprovalsCountService implements ReadPendingApprovalsCountUseCase {

    private final PendingApprovalsCounter counter;

    public ReadPendingApprovalsCountService(PendingApprovalsCounter counter) {
        this.counter = counter;
    }

    @Override
    public PendingApprovalsCountResponse readPendingApprovalsCount() {
        return counter.countForCurrentCaller();
    }
}
