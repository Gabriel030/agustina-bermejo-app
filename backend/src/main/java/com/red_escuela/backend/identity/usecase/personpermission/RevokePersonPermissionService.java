package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.specialist.PersonPermissionRevoker;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.identity.dto.RevokePersonPermissionRequest;

@UseCase
public class RevokePersonPermissionService implements RevokePersonPermissionUseCase {

    private final PersonPermissionRevoker revoker;

    public RevokePersonPermissionService(PersonPermissionRevoker revoker) {
        this.revoker = revoker;
    }

    @Override
    public void revokePermission(Long personId, Long extensionId, RevokePersonPermissionRequest request) {
        revoker.revokeExtension(personId, extensionId, request.reason());
    }
}
