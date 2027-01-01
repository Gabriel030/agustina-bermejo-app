package com.red_escuela.backend.identity.usecase.personpermission;

import com.red_escuela.backend.identity.specialist.PersonPermissionExtender;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.identity.dto.GrantPersonPermissionRequest;
import com.red_escuela.backend.identity.dto.PersonPermissionExtensionResponse;

@UseCase
public class GrantPersonPermissionService implements GrantPersonPermissionUseCase {

    private final PersonPermissionExtender extender;

    public GrantPersonPermissionService(PersonPermissionExtender extender) {
        this.extender = extender;
    }

    @Override
    public PersonPermissionExtensionResponse grantPermission(Long personId, GrantPersonPermissionRequest request) {
        return extender.grantExtension(personId, request);
    }
}
