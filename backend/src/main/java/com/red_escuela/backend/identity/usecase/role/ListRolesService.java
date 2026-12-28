package com.red_escuela.backend.identity.usecase.role;

import com.red_escuela.backend.identity.dto.RoleListResponse;
import com.red_escuela.backend.identity.specialist.RoleCatalogReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListRolesService implements ListRolesUseCase {

    private final RoleCatalogReader reader;

    public ListRolesService(RoleCatalogReader reader) {
        this.reader = reader;
    }

    @Override
    public RoleListResponse list() {
        return reader.read();
    }
}
