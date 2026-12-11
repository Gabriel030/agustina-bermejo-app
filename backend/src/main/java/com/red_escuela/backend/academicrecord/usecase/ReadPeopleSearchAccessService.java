package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.PeopleSearchAccessResponse;
import com.red_escuela.backend.academicrecord.specialist.PeopleSearchPermissions;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadPeopleSearchAccessService implements ReadPeopleSearchAccessUseCase {

    private final PeopleSearchPermissions permissions;

    public ReadPeopleSearchAccessService(PeopleSearchPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public PeopleSearchAccessResponse read() {
        return permissions.ofCurrentActor();
    }
}
