package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.PermissionGridChange;
import com.red_escuela.backend.identity.dto.UpdatePermissionGridRequest;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.exception.DirectorFixedPermissionNotRevocableException;
import com.red_escuela.backend.identity.exception.DuplicatePermissionGridChangeException;
import com.red_escuela.backend.identity.exception.FixedToDirectorPermissionNotEditableException;
import com.red_escuela.backend.identity.exception.PermissionGridForbiddenException;
import com.red_escuela.backend.identity.exception.PermissionRoleNotEligibleException;
import com.red_escuela.backend.identity.exception.SensitivePermissionConfirmationRequiredException;
import com.red_escuela.backend.identity.exception.UnknownPermissionCodeException;
import com.red_escuela.backend.identity.exception.UnknownPermissionRoleException;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PermissionGridEditor {

    private final PermissionGridRoles gridRoles;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final IdentityAuditRecorder auditRecorder;
    private final PermissionSnapshotInvalidator snapshotInvalidator;
    private final PersonPermissionExtensionReconciler extensionReconciler;

    public PermissionGridEditor(PermissionGridRoles gridRoles, PermissionRepository permissionRepository,
                                RolePermissionRepository rolePermissionRepository,
                                IdentityAuditRecorder auditRecorder, PermissionSnapshotInvalidator snapshotInvalidator,
                                PersonPermissionExtensionReconciler extensionReconciler) {
        this.gridRoles = gridRoles;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.auditRecorder = auditRecorder;
        this.snapshotInvalidator = snapshotInvalidator;
        this.extensionReconciler = extensionReconciler;
    }

    @Transactional
    public void edit(UpdatePermissionGridRequest request) {
        if (!PermissionGridRoles.isCurrentUserDirector()) {
            throw new PermissionGridForbiddenException();
        }
        Map<String, Permission> permissionByCode = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getCode, Function.identity()));
        Map<String, Role> rolesByName = gridRoles.byName();
        validate(request.changes(), rolesByName, permissionByCode, Boolean.TRUE.equals(request.sensitiveConfirmed()));
        for (PermissionGridChange change : request.changes()) {
            applyChange(change, permissionByCode.get(change.permissionCode()), request.reason());
        }
        reconcileExtensions(request.changes(), rolesByName, permissionByCode);
        snapshotInvalidator.invalidateAfterCommit();
    }

    private void reconcileExtensions(List<PermissionGridChange> changes, Map<String, Role> rolesByName,
                                     Map<String, Permission> permissionByCode) {
        changes.stream().collect(Collectors.groupingBy(PermissionGridChange::role))
                .forEach((roleName, roleChanges) -> extensionReconciler.archiveRedundantExtensions(
                        rolesByName.get(roleName),
                        permissionIdsWhereGranted(roleChanges, true, permissionByCode),
                        permissionIdsWhereGranted(roleChanges, false, permissionByCode)));
    }

    private List<Long> permissionIdsWhereGranted(List<PermissionGridChange> changes, boolean granted,
                                                 Map<String, Permission> permissionByCode) {
        return changes.stream()
                .filter(change -> change.granted() == granted)
                .map(change -> permissionByCode.get(change.permissionCode()).getId())
                .toList();
    }

    private void validate(List<PermissionGridChange> changes, Map<String, Role> rolesByName,
                          Map<String, Permission> permissionByCode, boolean sensitiveConfirmed) {
        Set<String> seen = new HashSet<>();
        for (PermissionGridChange change : changes) {
            if (!rolesByName.containsKey(change.role())) {
                throw new UnknownPermissionRoleException(change.role());
            }
            Permission permission = permissionByCode.get(change.permissionCode());
            if (permission == null) {
                throw new UnknownPermissionCodeException(change.permissionCode());
            }
            if (!seen.add(change.role() + "|" + change.permissionCode())) {
                throw new DuplicatePermissionGridChangeException(change.role(), change.permissionCode());
            }
            boolean targetsDirector = PermissionGridRoles.DIRECTOR.equals(change.role());
            if (targetsDirector && (permission.isFixedToDirector() || permission.isDirectorIrrevocable()) && !change.granted()) {
                throw new DirectorFixedPermissionNotRevocableException(permission.getCode());
            }
            if (!targetsDirector && permission.isFixedToDirector() && change.granted()) {
                throw new FixedToDirectorPermissionNotEditableException(permission.getCode());
            }
            if (change.granted() && !PermissionRoleEligibility.isEligible(permission, rolesByName.get(change.role()))) {
                throw new PermissionRoleNotEligibleException(permission.getCode(), change.role());
            }
            if (permission.isSensitive() && !sensitiveConfirmed) {
                throw new SensitivePermissionConfirmationRequiredException(permission.getCode());
            }
        }
    }

    private void applyChange(PermissionGridChange change, Permission permission, String reason) {
        var existing = rolePermissionRepository.findByRoleAndPermissionId(change.role(), permission.getId());
        if (change.granted() && existing.isEmpty()) {
            rolePermissionRepository.save(RolePermission.builder()
                    .role(change.role()).permissionId(permission.getId()).build());
            recordChange(permission, change.role(), true, reason);
        } else if (!change.granted() && existing.isPresent()) {
            rolePermissionRepository.delete(existing.get());
            recordChange(permission, change.role(), false, reason);
        }
    }

    private void recordChange(Permission permission, String role, boolean granted, String reason) {
        if (permission.isSensitive()) {
            auditRecorder.recordPermissionSensitiveChanged(permission.getId(), permission.getCode(), role, granted, reason);
        } else {
            auditRecorder.recordPermissionGridChanged(permission.getId(), role, granted, reason);
        }
    }
}
