package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.CreateRoleRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;

public interface CreateRoleUseCase {
    RoleListItemResponse create(CreateRoleRequest request);
}
