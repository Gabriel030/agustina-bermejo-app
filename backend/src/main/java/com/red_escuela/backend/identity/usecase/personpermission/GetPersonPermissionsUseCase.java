package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.dto.PersonPermissionsResponse;

public interface GetPersonPermissionsUseCase {

    PersonPermissionsResponse getPermissions(Long personId, String role);
}
