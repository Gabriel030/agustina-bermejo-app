package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.DeleteRoleRequest;
import com.red_escuela.backend.identity.specialist.RoleRemover;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DeleteRoleService implements DeleteRoleUseCase {

    private final RoleRemover specialist;

    public DeleteRoleService(RoleRemover specialist) {
        this.specialist = specialist;
    }

    @Override
    public void delete(String code, DeleteRoleRequest request) {
        specialist.remove(code, request.reason());
    }
}
