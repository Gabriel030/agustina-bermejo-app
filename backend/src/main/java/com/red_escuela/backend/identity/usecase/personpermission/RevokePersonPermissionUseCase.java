package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.dto.RevokePersonPermissionRequest;

public interface RevokePersonPermissionUseCase {

    void revokePermission(Long personId, Long extensionId, RevokePersonPermissionRequest request);
}
