package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RestoreRoleBaseRequest;
import com.red_escuela.backend.identity.dto.RolePermissionDifference;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RoleBaseRestorer {
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PersonRepository personRepository;
    private final RoleFinder roleFinder;
    private final RolePermissionDiffReader diffReader;
    private final RolePermissionValidator validator;
    private final SessionRevoker sessionRevoker;
    private final IdentityAuditRecorder auditRecorder;
    private final PermissionSnapshotInvalidator snapshotInvalidator;
    private final PersonPermissionExtensionReconciler extensionReconciler;

    public RoleBaseRestorer(PermissionRepository permissionRepository, RolePermissionRepository rolePermissionRepository,
                            PersonRepository personRepository, RoleFinder roleFinder, RolePermissionDiffReader diffReader,
                            RolePermissionValidator validator, SessionRevoker sessionRevoker,
                            IdentityAuditRecorder auditRecorder, PermissionSnapshotInvalidator snapshotInvalidator,
                            PersonPermissionExtensionReconciler extensionReconciler) {
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.personRepository = personRepository;
        this.roleFinder = roleFinder;
        this.diffReader = diffReader;
        this.validator = validator;
        this.sessionRevoker = sessionRevoker;
        this.auditRecorder = auditRecorder;
        this.snapshotInvalidator = snapshotInvalidator;
        this.extensionReconciler = extensionReconciler;
    }

    @Transactional
    public Role restore(String code, RestoreRoleBaseRequest request) {
        Role role = roleFinder.findByCode(code);
        RolePermissionDifference difference = diffReader.readByRoleName(List.of(role)).get(code);
        if (difference.added().isEmpty() && difference.removed().isEmpty()) {
            return role;
        }
        Map<String, Permission> permissionByCode = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getCode, Function.identity()));
        List<Permission> regranted = difference.removed().stream().map(permissionByCode::get).toList();
        validator.requireEligible(regranted, role);
        validator.requireSensitiveConfirmation(regranted, request.sensitiveConfirmed());
        difference.added().forEach(permissionCode -> rolePermissionRepository
                .findByRoleAndPermissionId(code, permissionByCode.get(permissionCode).getId())
                .ifPresent(rolePermissionRepository::delete));
        rolePermissionRepository.saveAll(regranted.stream()
                .map(permission -> RolePermission.builder()
                        .role(code).roleId(role.getId()).permissionId(permission.getId()).build())
                .toList());
        extensionReconciler.archiveRedundantExtensions(role,
                regranted.stream().map(Permission::getId).toList(),
                difference.added().stream().map(permissionCode -> permissionByCode.get(permissionCode).getId()).toList());
        auditRecorder.recordRoleBaseRestored(role, difference, request.reason());
        snapshotInvalidator.invalidateAfterCommit();
        personRepository.findByRolesName(code).forEach(sessionRevoker::revokeAllSessions);
        return role;
    }
}
