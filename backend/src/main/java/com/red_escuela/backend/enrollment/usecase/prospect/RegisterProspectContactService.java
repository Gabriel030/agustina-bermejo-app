package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.enrollment.service.RegisterProspectContactTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RegisterProspectContactService implements RegisterProspectContactUseCase {

    private final RegisterProspectContactTransaction registerProspectContactTransaction;

    public RegisterProspectContactService(RegisterProspectContactTransaction registerProspectContactTransaction) {
        this.registerProspectContactTransaction = registerProspectContactTransaction;
    }

    @Override
    public ProspectContactResponse register(RegisterProspectContactCommand command) {
        return registerProspectContactTransaction.register(command.studentId(), command.request());
    }
}
