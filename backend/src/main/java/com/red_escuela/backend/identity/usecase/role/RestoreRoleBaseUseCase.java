package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.RestoreRoleBaseRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;

public interface RestoreRoleBaseUseCase {
    RoleListItemResponse restore(String code, RestoreRoleBaseRequest request);
}
