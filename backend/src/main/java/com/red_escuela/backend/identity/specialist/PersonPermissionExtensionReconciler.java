package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;

@Component
public class PersonPermissionExtensionReconciler {

    private static final String GRANTED_BY_ROLE_REASON = "Lo otorga el rol";
    private static final String NO_LONGER_GRANTED_BY_ROLE_REASON = "El rol ya no lo otorga";

    private final PersonPermissionExtensionRepository extensionRepository;
    private final PersonPermissionArchiver archiver;

    public PersonPermissionExtensionReconciler(PersonPermissionExtensionRepository extensionRepository,
                                               PersonPermissionArchiver archiver) {
        this.extensionRepository = extensionRepository;
        this.archiver = archiver;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archiveRedundantExtensions(Role role, Collection<Long> grantedPermissionIds,
                                           Collection<Long> revokedPermissionIds) {
        archive(role, grantedPermissionIds, PersonPermissionEffect.ADDED, GRANTED_BY_ROLE_REASON);
        archive(role, revokedPermissionIds, PersonPermissionEffect.REDUCED, NO_LONGER_GRANTED_BY_ROLE_REASON);
    }

    private void archive(Role role, Collection<Long> permissionIds, PersonPermissionEffect effect, String reason) {
        if (permissionIds.isEmpty()) {
            return;
        }
        extensionRepository
                .findByRoleIdAndPermissionIdInAndEffectAndRevokedAtIsNull(role.getId(), permissionIds, effect)
                .forEach(extension -> archiver.archiveRedundant(extension, reason));
    }
}
