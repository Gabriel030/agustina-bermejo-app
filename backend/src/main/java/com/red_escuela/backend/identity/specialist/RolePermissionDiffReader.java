package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RolePermissionDifference;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.RoleBasePermission;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.RoleBasePermissionRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RolePermissionDiffReader {
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RoleBasePermissionRepository roleBasePermissionRepository;

    public RolePermissionDiffReader(PermissionRepository permissionRepository,
                                    RolePermissionRepository rolePermissionRepository,
                                    RoleBasePermissionRepository roleBasePermissionRepository) {
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.roleBasePermissionRepository = roleBasePermissionRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, RolePermissionDifference> readByRoleName(Collection<Role> roles) {
        Map<Long, String> codeById = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getId, Permission::getCode));
        Map<String, Set<String>> effective = rolePermissionRepository.findAll().stream()
                .collect(Collectors.groupingBy(RolePermission::getRole,
                        Collectors.mapping(grant -> codeById.get(grant.getPermissionId()), Collectors.toSet())));
        Map<Long, Set<String>> base = roleBasePermissionRepository.findAll().stream()
                .map(RoleBasePermission::getId)
                .collect(Collectors.groupingBy(id -> id.getRoleId(),
                        Collectors.mapping(id -> codeById.get(id.getPermissionId()), Collectors.toSet())));
        Map<String, RolePermissionDifference> differences = new HashMap<>();
        for (Role role : roles) {
            Set<String> granted = effective.getOrDefault(role.getName(), Set.of());
            Set<String> baseline = base.getOrDefault(role.getId(), Set.of());
            differences.put(role.getName(), new RolePermissionDifference(
                    minus(granted, baseline), minus(baseline, granted)));
        }
        return differences;
    }

    private static List<String> minus(Set<String> left, Set<String> right) {
        return left.stream().filter(code -> !right.contains(code)).sorted().toList();
    }
}
