package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.dto.RestorePersonPermissionsRequest;
import com.red_escuela.backend.identity.dto.RestoredPersonPermissionsResponse;

public interface RestorePersonPermissionsUseCase {

    RestoredPersonPermissionsResponse restorePermissions(Long personId, RestorePersonPermissionsRequest request);
}
