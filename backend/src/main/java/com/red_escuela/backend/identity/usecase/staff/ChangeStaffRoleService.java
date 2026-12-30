package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.service.ChangeStaffRoleTransaction;
import com.red_escuela.backend.identity.service.UpdatedStaff;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeStaffRoleService implements ChangeStaffRoleUseCase {
    private final ChangeStaffRoleTransaction changeStaffRoleTransaction;

    public ChangeStaffRoleService(ChangeStaffRoleTransaction changeStaffRoleTransaction) {
        this.changeStaffRoleTransaction = changeStaffRoleTransaction;
    }

    @Override
    public StaffUseCaseResult changeRole(ChangeStaffRoleCommand command) {
        UpdatedStaff updated = changeStaffRoleTransaction.changeRole(command.personId(), command.request());
        return new StaffUseCaseResult(updated.person(), updated.roles());
    }
}
