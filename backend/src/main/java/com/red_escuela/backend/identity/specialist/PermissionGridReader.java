package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.PermissionGridResponse;
import com.red_escuela.backend.identity.dto.RolePermissionDifference;
import com.red_escuela.backend.identity.dto.RolePermissionsResponse;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PermissionGridReader {

    private final PermissionGridRoles gridRoles;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RolePermissionDiffReader diffReader;
    private final RoleExtensionCounter extensionCounter;

    public PermissionGridReader(PermissionGridRoles gridRoles, PermissionRepository permissionRepository,
                                RolePermissionRepository rolePermissionRepository,
                                RolePermissionDiffReader diffReader, RoleExtensionCounter extensionCounter) {
        this.gridRoles = gridRoles;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.diffReader = diffReader;
        this.extensionCounter = extensionCounter;
    }

    @Transactional(readOnly = true)
    public PermissionGridResponse read() {
        List<String> roles = gridRoles.names();
        List<Permission> permissions = permissionRepository.findAllByOrderByModuleAscCodeAsc();
        Map<Long, Permission> permissionById = permissions.stream()
                .collect(Collectors.toMap(Permission::getId, Function.identity()));
        Map<String, TreeSet<String>> grantedByRole = new HashMap<>();
        for (RolePermission grant : rolePermissionRepository.findAll()) {
            Permission permission = permissionById.get(grant.getPermissionId());
            if (permission != null) {
                grantedByRole.computeIfAbsent(grant.getRole(), key -> new TreeSet<>()).add(permission.getCode());
            }
        }
        List<RolePermissionsResponse> roleRows = new ArrayList<>();
        Map<String, RolePermissionDifference> differences = diffReader.readByRoleName(gridRoles.ordered());
        var extensionsByRole = extensionCounter.readInForceByRoleName();
        for (String role : roles) {
            var roleExtensions = extensionsByRole.getOrDefault(role, List.of());
            List<String> codes = List.copyOf(grantedByRole.getOrDefault(role, new TreeSet<>()));
            RolePermissionDifference difference = differences.getOrDefault(role, RolePermissionDifference.none());
            roleRows.add(new RolePermissionsResponse(role, codes, difference.added(), difference.removed(),
                    extensionCounter.countExtendedPersons(roleExtensions),
                    extensionCounter.countAffectedByPermission(roleExtensions, Set.copyOf(codes))));
        }
        return new PermissionGridResponse(List.copyOf(roleRows), PermissionGridRoles.isCurrentUserDirector());
    }
}
