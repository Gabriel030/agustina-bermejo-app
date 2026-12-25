package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.shared.permission.ExtensionEffect;
import com.red_escuela.backend.shared.permission.PersonPermissionExtensionSource;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshot;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshot.ExtensionGrant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class TablePersonPermissionExtensionSource implements PersonPermissionExtensionSource {

    private final PersonPermissionExtensionRepository repository;

    public TablePersonPermissionExtensionSource(PersonPermissionExtensionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public PersonPermissionSnapshot load(Long personId, String roleName, LocalDateTime now) {
        List<ExtensionGrant> grants = repository.findInForceByPersonAndRole(personId, roleName, now).stream()
                .map(row -> new ExtensionGrant(row.permissionCode(), ExtensionEffect.valueOf(row.effect().name()), row.expiresAt()))
                .toList();
        return new PersonPermissionSnapshot(grants);
    }
}
