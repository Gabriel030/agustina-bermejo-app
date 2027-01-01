package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.UpdateRoleRequest;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.exception.RoleAlreadyExistsException;
import com.red_escuela.backend.identity.exception.RoleChangedSinceReadException;
import com.red_escuela.backend.identity.exception.RoleHasPeopleException;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class RoleEditor {
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final PersonRepository personRepository;
    private final RoleFinder roleFinder;
    private final RolePermissionValidator validator;
    private final IdentityAuditRecorder auditRecorder;

    public RoleEditor(RoleRepository roleRepository, RolePermissionRepository rolePermissionRepository,
                      PermissionRepository permissionRepository, PersonRepository personRepository, RoleFinder roleFinder,
                      RolePermissionValidator validator, IdentityAuditRecorder auditRecorder) {
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.permissionRepository = permissionRepository;
        this.personRepository = personRepository;
        this.roleFinder = roleFinder;
        this.validator = validator;
        this.auditRecorder = auditRecorder;
    }

    @Transactional
    public Role edit(String code, UpdateRoleRequest request) {
        Role role = roleFinder.findCustomizableByCode(code);
        if (role.getVersion() != request.version()) {
            throw new RoleChangedSinceReadException(code);
        }
        requireNoPeopleWhenDutiesChange(role, request);
        String previousLabel = role.getLabel();
        Optional.ofNullable(request.label()).map(String::trim).ifPresent(label -> rename(role, label));
        Optional.ofNullable(request.description()).ifPresent(role::setDescription);
        Optional.ofNullable(request.teaches()).ifPresent(role::setTeaches);
        Optional.ofNullable(request.admitsPreceptorAssignment()).ifPresent(role::setAdmitsPreceptorAssignment);
        Optional.ofNullable(request.assignableAsOwner()).ifPresent(role::setAssignableAsOwner);
        Optional.ofNullable(request.moneyAccess()).ifPresent(role::setMoneyAccess);
        validator.requireEligible(grantedPermissions(role), role);
        Role saved = roleRepository.saveAndFlush(role);
        auditRecorder.recordRoleUpdated(saved, previousLabel, saved.getLabel(), request.reason());
        return saved;
    }

    private void requireNoPeopleWhenDutiesChange(Role role, UpdateRoleRequest request) {
        boolean dutiesChange = request.teaches() != null && request.teaches() != role.isTeaches()
                || request.admitsPreceptorAssignment() != null
                && request.admitsPreceptorAssignment() != role.isAdmitsPreceptorAssignment();
        long personCount = dutiesChange ? personRepository.countByRoles_Name(role.getName()) : 0;
        if (personCount > 0) {
            throw new RoleHasPeopleException(role.getLabel(), personCount);
        }
    }

    private void rename(Role role, String label) {
        boolean taken = roleRepository.findAll().stream()
                .anyMatch(other -> !other.getId().equals(role.getId()) && other.getLabel().equalsIgnoreCase(label));
        if (taken) {
            throw new RoleAlreadyExistsException(label);
        }
        role.setLabel(label);
    }

    private List<Permission> grantedPermissions(Role role) {
        return permissionRepository.findAllById(rolePermissionRepository.findByRole(role.getName()).stream()
                .map(RolePermission::getPermissionId)
                .toList());
    }
}
