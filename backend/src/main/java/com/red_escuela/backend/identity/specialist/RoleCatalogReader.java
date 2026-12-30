package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.dto.RoleListResponse;
import com.red_escuela.backend.identity.dto.RoleResponse;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.repository.RolePersonCount;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RoleCatalogReader {

    private final PermissionGridRoles gridRoles;
    private final RoleRepository roleRepository;

    public RoleCatalogReader(PermissionGridRoles gridRoles, RoleRepository roleRepository) {
        this.gridRoles = gridRoles;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public RoleListResponse read() {
        Map<String, Long> personCountByRole = roleRepository.countActivePeopleByRole().stream()
                .collect(Collectors.toMap(RolePersonCount::getCode, RolePersonCount::getPersonCount));
        List<RoleListItemResponse> roles = gridRoles.ordered().stream()
                .map(role -> RoleListItemResponse.of(RoleResponse.from(role), personCountByRole.getOrDefault(role.getName(), 0L)))
                .toList();
        return new RoleListResponse(roles);
    }
}
