package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.dto.RoleListResponse;
import com.red_escuela.backend.identity.dto.RolePermissionDifference;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.RolePersonCount;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class RoleCatalogReader {
    private final PermissionGridRoles gridRoles;
    private final RoleRepository roleRepository;
    private final RolePermissionDiffReader diffReader;

    public RoleCatalogReader(PermissionGridRoles gridRoles, RoleRepository roleRepository,
                             RolePermissionDiffReader diffReader) {
        this.gridRoles = gridRoles;
        this.roleRepository = roleRepository;
        this.diffReader = diffReader;
    }

    @Transactional(readOnly = true)
    public RoleListResponse read() {
        Map<String, Long> personCountByRole = countPeople();
        List<Role> roles = gridRoles.ordered();
        Map<String, RolePermissionDifference> differences = diffReader.readByRoleName(roles);
        return new RoleListResponse(roles.stream()
                .map(role -> RoleListItemResponse.of(role, personCountByRole.getOrDefault(role.getName(), 0L),
                        differences.get(role.getName())))
                .toList());
    }

    @Transactional(readOnly = true)
    public RoleListItemResponse readOne(Role role) {
        return RoleListItemResponse.of(role, countPeople().getOrDefault(role.getName(), 0L),
                diffReader.readByRoleName(List.of(role)).get(role.getName()));
    }

    private Map<String, Long> countPeople() {
        return roleRepository.countActivePeopleByRole().stream()
                .collect(Collectors.toMap(RolePersonCount::getCode, RolePersonCount::getPersonCount));
    }
}
