package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.dto.GrantPersonPermissionRequest;
import com.red_escuela.backend.identity.dto.PersonPermissionExtensionResponse;

public interface GrantPersonPermissionUseCase {

    PersonPermissionExtensionResponse grantPermission(Long personId, GrantPersonPermissionRequest request);
}
