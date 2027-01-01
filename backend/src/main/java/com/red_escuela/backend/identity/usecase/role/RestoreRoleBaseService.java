package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.RestoreRoleBaseRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.specialist.RoleCatalogReader;
import com.red_escuela.backend.identity.specialist.RoleBaseRestorer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RestoreRoleBaseService implements RestoreRoleBaseUseCase {

    private final RoleBaseRestorer specialist;
    private final RoleCatalogReader reader;

    public RestoreRoleBaseService(RoleBaseRestorer specialist, RoleCatalogReader reader) {
        this.specialist = specialist;
        this.reader = reader;
    }

    @Override
    public RoleListItemResponse restore(String code, RestoreRoleBaseRequest request) {
        return reader.readOne(specialist.restore(code, request));
    }
}
