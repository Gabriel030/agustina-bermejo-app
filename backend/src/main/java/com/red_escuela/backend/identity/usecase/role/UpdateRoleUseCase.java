package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.UpdateRoleRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;

public interface UpdateRoleUseCase {
    RoleListItemResponse update(String code, UpdateRoleRequest request);
}
