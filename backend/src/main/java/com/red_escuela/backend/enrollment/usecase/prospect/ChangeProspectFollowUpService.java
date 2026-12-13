package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.service.ChangeProspectFollowUpTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeProspectFollowUpService implements ChangeProspectFollowUpUseCase {

    private final ChangeProspectFollowUpTransaction changeProspectFollowUpTransaction;

    public ChangeProspectFollowUpService(ChangeProspectFollowUpTransaction changeProspectFollowUpTransaction) {
        this.changeProspectFollowUpTransaction = changeProspectFollowUpTransaction;
    }

    @Override
    public ProspectFollowUpResponse changeProspectFollowUp(ChangeProspectFollowUpCommand command) {
        return changeProspectFollowUpTransaction.change(command.studentId(), command.request());
    }
}
