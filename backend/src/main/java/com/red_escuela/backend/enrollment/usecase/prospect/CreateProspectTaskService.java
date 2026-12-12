package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.service.CreateProspectTaskTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateProspectTaskService implements CreateProspectTaskUseCase {

    private final CreateProspectTaskTransaction createProspectTaskTransaction;

    public CreateProspectTaskService(CreateProspectTaskTransaction createProspectTaskTransaction) {
        this.createProspectTaskTransaction = createProspectTaskTransaction;
    }

    @Override
    public ProspectTaskResponse create(CreateProspectTaskCommand command) {
        return createProspectTaskTransaction.create(command.studentId(), command.request());
    }
}
