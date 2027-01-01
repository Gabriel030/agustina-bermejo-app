package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.UpdateRoleRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.specialist.RoleCatalogReader;
import com.red_escuela.backend.identity.specialist.RoleEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateRoleService implements UpdateRoleUseCase {

    private final RoleEditor specialist;
    private final RoleCatalogReader reader;

    public UpdateRoleService(RoleEditor specialist, RoleCatalogReader reader) {
        this.specialist = specialist;
        this.reader = reader;
    }

    @Override
    public RoleListItemResponse update(String code, UpdateRoleRequest request) {
        return reader.readOne(specialist.edit(code, request));
    }
}
