package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.specialist.PersonPermissionReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.identity.dto.PersonPermissionsResponse;

@UseCase
public class GetPersonPermissionsService implements GetPersonPermissionsUseCase {

    private final PersonPermissionReader reader;

    public GetPersonPermissionsService(PersonPermissionReader reader) {
        this.reader = reader;
    }

    @Override
    public PersonPermissionsResponse getPermissions(Long personId, String role) {
        return reader.readEffectivePermissions(personId, role);
    }
}
