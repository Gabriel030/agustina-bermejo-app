package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.RoleHasPeopleException;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RoleRemover {
    private final RoleRepository roleRepository;
    private final PersonRepository personRepository;
    private final PersonPermissionExtensionRepository extensionRepository;
    private final RoleFinder roleFinder;
    private final IdentityAuditRecorder auditRecorder;
    private final PermissionSnapshotInvalidator snapshotInvalidator;

    public RoleRemover(RoleRepository roleRepository, PersonRepository personRepository,
                       PersonPermissionExtensionRepository extensionRepository, RoleFinder roleFinder,
                       IdentityAuditRecorder auditRecorder, PermissionSnapshotInvalidator snapshotInvalidator) {
        this.roleRepository = roleRepository;
        this.personRepository = personRepository;
        this.extensionRepository = extensionRepository;
        this.roleFinder = roleFinder;
        this.auditRecorder = auditRecorder;
        this.snapshotInvalidator = snapshotInvalidator;
    }

    @Transactional
    public void remove(String code, String reason) {
        Role role = roleFinder.findCustomizableByCode(code);
        long personCount = personRepository.countByRoles_Name(code);
        if (personCount > 0) {
            throw new RoleHasPeopleException(role.getLabel(), personCount);
        }
        extensionRepository.deleteByRoleId(role.getId());
        auditRecorder.recordRoleDeleted(role, reason);
        roleRepository.delete(role);
        snapshotInvalidator.invalidateAfterCommit();
    }
}
