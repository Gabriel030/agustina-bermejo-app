package com.red_escuela.backend.identity.usecase.permission;

import com.red_escuela.backend.identity.dto.MyPermissionsResponse;
import com.red_escuela.backend.identity.specialist.OwnPermissionsReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetMyPermissionsService implements GetMyPermissionsUseCase {

    private final OwnPermissionsReader reader;

    public GetMyPermissionsService(OwnPermissionsReader reader) {
        this.reader = reader;
    }

    @Override
    public MyPermissionsResponse get() {
        return reader.read();
    }
}
