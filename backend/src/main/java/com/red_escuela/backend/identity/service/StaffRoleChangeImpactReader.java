package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.TeachingAssignmentView;
import com.red_escuela.backend.identity.dto.PermissionResponse;
import com.red_escuela.backend.identity.dto.StaffTeachingAssignmentResponse;
import com.red_escuela.backend.identity.dto.StaffRoleChangeImpactResponse;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.exception.InvalidStaffRoleException;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class StaffRoleChangeImpactReader {
    private static final int SHORT_LIST_SIZE = 5;

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final StaffTeachingAssignmentsReader staffTeachingAssignmentsReader;

    public StaffRoleChangeImpactReader(PermissionRepository permissionRepository, RoleRepository roleRepository,
                                       RolePermissionRepository rolePermissionRepository,
                                       StaffTeachingAssignmentsReader staffTeachingAssignmentsReader) {
        this.staffTeachingAssignmentsReader = staffTeachingAssignmentsReader;
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Transactional(readOnly = true)
    public StaffRoleChangeImpactResponse read(String fromRole, String toRole, Long personId) {
        requireStaffRole(fromRole);
        requireStaffRole(toRole);
        Set<Long> fromIds = grantedPermissionIds(fromRole);
        Set<Long> toIds = grantedPermissionIds(toRole);
        List<PermissionResponse> gained = permissionsOf(toIds, fromIds);
        List<PermissionResponse> lost = permissionsOf(fromIds, toIds);
        List<TeachingAssignmentView> assignments = teachingAssignmentsOf(fromRole, personId);
        List<StaffTeachingAssignmentResponse> shortList = assignments.stream()
                .limit(SHORT_LIST_SIZE)
                .map(assignment -> new StaffTeachingAssignmentResponse(assignment.kind(), assignment.referenceId(),
                        assignment.label()))
                .toList();
        return new StaffRoleChangeImpactResponse(fromRole, toRole, gained, lost, assignments.size(), shortList);
    }

    private List<TeachingAssignmentView> teachingAssignmentsOf(String fromRole, Long personId) {
        if (personId == null || !roleRepository.findByName(fromRole).map(Role::isTeaches).orElse(false)) {
            return List.of();
        }
        return staffTeachingAssignmentsReader.readActiveAssignments(personId);
    }

    private void requireStaffRole(String role) {
        boolean assignableStaff = roleRepository.findByName(role).map(Role::isAssignableStaff).orElse(false);
        if (!assignableStaff) {
            throw new InvalidStaffRoleException(role);
        }
    }

    private Set<Long> grantedPermissionIds(String role) {
        return rolePermissionRepository.findByRole(role).stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toSet());
    }

    private List<PermissionResponse> permissionsOf(Set<Long> included, Set<Long> excluded) {
        return permissionRepository.findAllById(included).stream()
                .filter(permission -> !excluded.contains(permission.getId()))
                .sorted(Comparator.comparing(Permission::getModule).thenComparing(Permission::getCode))
                .map(permission -> new PermissionResponse(permission.getCode(), permission.getDescription(),
                        permission.isFixedToDirector(), permission.isDirectorIrrevocable(), permission.isSensitive()))
                .toList();
    }
}
