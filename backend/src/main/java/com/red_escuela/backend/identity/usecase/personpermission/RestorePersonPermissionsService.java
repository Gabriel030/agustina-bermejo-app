package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.specialist.PersonPermissionRevoker;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.identity.dto.RestorePersonPermissionsRequest;
import com.red_escuela.backend.identity.dto.RestoredPersonPermissionsResponse;

@UseCase
public class RestorePersonPermissionsService implements RestorePersonPermissionsUseCase {

    private final PersonPermissionRevoker revoker;

    public RestorePersonPermissionsService(PersonPermissionRevoker revoker) {
        this.revoker = revoker;
    }

    @Override
    public RestoredPersonPermissionsResponse restorePermissions(Long personId, RestorePersonPermissionsRequest request) {
        return new RestoredPersonPermissionsResponse(revoker.restoreRole(personId, request));
    }
}
