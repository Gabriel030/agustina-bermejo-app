package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectApplicationResponse;
import com.red_escuela.backend.enrollment.service.StartProspectApplicationTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class StartProspectApplicationService implements StartProspectApplicationUseCase {

    private final StartProspectApplicationTransaction startProspectApplicationTransaction;

    public StartProspectApplicationService(StartProspectApplicationTransaction startProspectApplicationTransaction) {
        this.startProspectApplicationTransaction = startProspectApplicationTransaction;
    }

    @Override
    public ProspectApplicationResponse start(StartProspectApplicationCommand command) {
        return startProspectApplicationTransaction.start(command.studentId(), command.request().programId(),
                command.request().cohortId());
    }
}
