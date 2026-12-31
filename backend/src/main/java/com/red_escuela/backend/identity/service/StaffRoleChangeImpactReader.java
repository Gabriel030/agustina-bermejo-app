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
    public StaffRoleChangeImpactResponse read(List<String> fromRoles, List<String> toRoles, Long personId) {
        List<Role> from = fromRoles.stream().distinct().map(this::requireStaffRole).toList();
        List<Role> to = toRoles.stream().distinct().map(this::requireStaffRole).toList();
        Set<Long> fromIds = grantedPermissionIds(from);
        Set<Long> toIds = grantedPermissionIds(to);
        List<PermissionResponse> gained = permissionsOf(toIds, fromIds);
        List<PermissionResponse> lost = permissionsOf(fromIds, toIds);
        List<TeachingAssignmentView> assignments = teachingAssignmentsOf(from, to, personId);
        List<StaffTeachingAssignmentResponse> shortList = assignments.stream()
                .limit(SHORT_LIST_SIZE)
                .map(assignment -> new StaffTeachingAssignmentResponse(assignment.kind(), assignment.referenceId(),
                        assignment.label()))
                .toList();
        return new StaffRoleChangeImpactResponse(from.stream().map(Role::getName).toList(),
                to.stream().map(Role::getName).toList(), gained, lost, assignments.size(), shortList);
    }

    private List<TeachingAssignmentView> teachingAssignmentsOf(List<Role> from, List<Role> to, Long personId) {
        if (personId == null || from.stream().noneMatch(Role::isTeaches) || to.stream().anyMatch(Role::isTeaches)) {
            return List.of();
        }
        return staffTeachingAssignmentsReader.readActiveAssignments(personId);
    }

    private Role requireStaffRole(String name) {
        return roleRepository.findByName(name)
                .filter(Role::isAssignableStaff)
                .orElseThrow(() -> new InvalidStaffRoleException(name));
    }

    private Set<Long> grantedPermissionIds(List<Role> roles) {
        return roles.stream()
                .flatMap(role -> rolePermissionRepository.findByRole(role.getName()).stream())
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
