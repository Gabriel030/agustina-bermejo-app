package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.service.CompleteProspectTaskTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CompleteProspectTaskService implements CompleteProspectTaskUseCase {

    private final CompleteProspectTaskTransaction completeProspectTaskTransaction;

    public CompleteProspectTaskService(CompleteProspectTaskTransaction completeProspectTaskTransaction) {
        this.completeProspectTaskTransaction = completeProspectTaskTransaction;
    }

    @Override
    public ProspectTaskResponse complete(Long taskId) {
        return completeProspectTaskTransaction.complete(taskId);
    }
}
