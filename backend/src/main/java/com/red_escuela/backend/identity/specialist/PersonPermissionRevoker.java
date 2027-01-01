package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RestorePersonPermissionsRequest;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonPermissionConfirmationRequiredException;
import com.red_escuela.backend.identity.exception.PersonPermissionExtensionNotFoundException;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class PersonPermissionRevoker {

    private final PersonPermissionTargetResolver targetResolver;
    private final PersonPermissionExtensionRepository extensionRepository;
    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final PersonPermissionArchiver archiver;
    private final IdentityAuditRecorder auditRecorder;

    public PersonPermissionRevoker(PersonPermissionTargetResolver targetResolver,
                                   PersonPermissionExtensionRepository extensionRepository,
                                   PermissionRepository permissionRepository, RoleRepository roleRepository,
                                   PersonPermissionArchiver archiver, IdentityAuditRecorder auditRecorder) {
        this.targetResolver = targetResolver;
        this.extensionRepository = extensionRepository;
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.archiver = archiver;
        this.auditRecorder = auditRecorder;
    }

    @Transactional
    public void revokeExtension(Long personId, Long extensionId, String reason) {
        Person person = targetResolver.lockEditablePerson(personId);
        PersonPermissionExtension extension = extensionRepository.findById(extensionId)
                .filter(found -> found.getPersonId().equals(personId) && found.getRevokedAt() == null)
                .orElseThrow(() -> new PersonPermissionExtensionNotFoundException(extensionId));
        String roleName = roleRepository.findById(extension.getRoleId()).map(Role::getName).orElseThrow();
        targetResolver.findEditableRole(person, roleName);
        archiver.archive(extension, reason);
    }

    @Transactional
    public int restoreRole(Long personId, RestorePersonPermissionsRequest request) {
        Person person = targetResolver.lockEditablePerson(personId);
        Role role = targetResolver.findEditableRole(person, request.role());
        List<PersonPermissionExtension> inForce = extensionRepository
                .findByPersonIdAndRoleIdAndRevokedAtIsNull(personId, role.getId());
        if (inForce.isEmpty()) {
            return 0;
        }
        if (!Boolean.TRUE.equals(request.sensitiveConfirmed())) {
            permissionRepository.findAllById(inForce.stream().map(PersonPermissionExtension::getPermissionId).toList())
                    .stream()
                    .filter(Permission::isSensitive)
                    .findFirst()
                    .ifPresent(permission -> {
                        throw new PersonPermissionConfirmationRequiredException(permission.getCode());
                    });
        }
        inForce.forEach(extension -> archiver.archive(extension, request.reason()));
        auditRecorder.recordPersonPermissionsRestored(personId, role.getName(), inForce.size(), request.reason());
        return inForce.size();
    }
}
