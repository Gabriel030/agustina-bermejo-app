package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.shared.permission.PersonPermissionExtensionSource;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshot;

import java.time.LocalDateTime;

public class EmptyPersonPermissionExtensionSource implements PersonPermissionExtensionSource {

    @Override
    public PersonPermissionSnapshot load(Long personId, String roleName, LocalDateTime now) {
        return PersonPermissionSnapshot.EMPTY;
    }
}
