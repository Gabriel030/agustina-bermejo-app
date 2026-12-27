package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.dto.RoleListResponse;
import com.red_escuela.backend.identity.dto.RoleResponse;
import com.red_escuela.backend.identity.entity.Role;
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

    private static final String PLATFORM_ADMIN = "PLATFORM_ADMIN";

    private final RoleRepository roleRepository;

    public RoleCatalogReader(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public RoleListResponse read() {
        Map<String, Long> personCountByRole = roleRepository.countActivePeopleByRole().stream()
                .collect(Collectors.toMap(RolePersonCount::getCode, RolePersonCount::getPersonCount));
        List<RoleListItemResponse> roles = roleRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .filter(role -> !PLATFORM_ADMIN.equals(role.getName()))
                .map(role -> RoleListItemResponse.of(RoleResponse.from(role), personCountByRole.getOrDefault(role.getName(), 0L)))
                .toList();
        return new RoleListResponse(roles);
    }
}
