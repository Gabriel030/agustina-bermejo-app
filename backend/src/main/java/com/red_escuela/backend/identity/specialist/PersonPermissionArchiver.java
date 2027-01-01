package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Component
public class PersonPermissionArchiver {

    private static final String EXPIRED_REASON = "Venció el plazo otorgado";

    private final PersonPermissionExtensionRepository extensionRepository;
    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final IdentityAuditRecorder auditRecorder;
    private final PersonPermissionCacheInvalidator cacheInvalidator;
    private final Clock clock;

    public PersonPermissionArchiver(PersonPermissionExtensionRepository extensionRepository,
                                    PermissionRepository permissionRepository, RoleRepository roleRepository,
                                    IdentityAuditRecorder auditRecorder,
                                    PersonPermissionCacheInvalidator cacheInvalidator, Clock clock) {
        this.extensionRepository = extensionRepository;
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.auditRecorder = auditRecorder;
        this.cacheInvalidator = cacheInvalidator;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archiveForRoles(Long personId, Collection<Long> roleIds, String reason) {
        if (roleIds.isEmpty()) {
            return;
        }
        extensionRepository.findByPersonIdAndRoleIdInAndRevokedAtIsNull(personId, roleIds)
                .forEach(extension -> archive(extension, reason));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archiveAll(Long personId, String reason) {
        extensionRepository.findByPersonIdAndRevokedAtIsNull(personId)
                .forEach(extension -> archive(extension, reason));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archive(PersonPermissionExtension extension, String reason) {
        if (isExpired(extension)) {
            archiveExpired(extension);
            return;
        }
        close(extension, currentActorId(), reason);
        auditRecorder.recordPersonPermissionRevoked(extension.getPersonId(), permissionCodeOf(extension),
                roleNameOf(extension), extension.getEffect(), reason);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archiveExpired(PersonPermissionExtension extension) {
        close(extension, null, EXPIRED_REASON);
        auditRecorder.recordPersonPermissionExpired(extension.getPersonId(), permissionCodeOf(extension),
                roleNameOf(extension), extension.getEffect(), EXPIRED_REASON);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archiveRedundant(PersonPermissionExtension extension, String reason) {
        if (isExpired(extension)) {
            archiveExpired(extension);
            return;
        }
        close(extension, null, reason);
        auditRecorder.recordPersonPermissionMadeRedundant(extension.getPersonId(), permissionCodeOf(extension),
                roleNameOf(extension), extension.getEffect(), reason);
    }

    public boolean isExpired(PersonPermissionExtension extension) {
        return extension.getExpiresAt() != null && !extension.getExpiresAt().isAfter(LocalDateTime.now(clock));
    }

    private void close(PersonPermissionExtension extension, Long revokedBy, String reason) {
        extension.setRevokedAt(LocalDateTime.now(clock));
        extension.setRevokedBy(revokedBy);
        extension.setRevokeReason(reason);
        extensionRepository.saveAndFlush(extension);
        cacheInvalidator.invalidateAfterCommit(extension.getPersonId());
    }

    private String permissionCodeOf(PersonPermissionExtension extension) {
        return permissionRepository.findById(extension.getPermissionId()).map(Permission::getCode).orElseThrow();
    }

    private String roleNameOf(PersonPermissionExtension extension) {
        return roleRepository.findById(extension.getRoleId()).map(Role::getName).orElseThrow();
    }

    private Long currentActorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException notAPerson) {
            return null;
        }
    }
}
