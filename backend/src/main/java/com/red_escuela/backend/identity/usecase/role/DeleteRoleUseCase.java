package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.DeleteRoleRequest;

public interface DeleteRoleUseCase {
    void delete(String code, DeleteRoleRequest request);
}
