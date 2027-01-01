package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.CreateRoleRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.specialist.RoleCatalogReader;
import com.red_escuela.backend.identity.specialist.RoleCreator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateRoleService implements CreateRoleUseCase {

    private final RoleCreator specialist;
    private final RoleCatalogReader reader;

    public CreateRoleService(RoleCreator specialist, RoleCatalogReader reader) {
        this.specialist = specialist;
        this.reader = reader;
    }

    @Override
    public RoleListItemResponse create(CreateRoleRequest request) {
        return reader.readOne(specialist.create(request));
    }
}
