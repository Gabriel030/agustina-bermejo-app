package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.service.ClaimProspectTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ClaimProspectService implements ClaimProspectUseCase {

    private final ClaimProspectTransaction claimProspectTransaction;

    public ClaimProspectService(ClaimProspectTransaction claimProspectTransaction) {
        this.claimProspectTransaction = claimProspectTransaction;
    }

    @Override
    public ProspectFollowUpResponse claim(ClaimProspectCommand command) {
        return claimProspectTransaction.claim(command.studentId(), command.version());
    }
}
