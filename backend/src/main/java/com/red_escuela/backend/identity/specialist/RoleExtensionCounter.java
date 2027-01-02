package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.PermissionExtensionCountResponse;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository.RoleExtensionRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
public class RoleExtensionCounter {

    private final PersonPermissionExtensionRepository extensionRepository;
    private final Clock clock;

    public RoleExtensionCounter(PersonPermissionExtensionRepository extensionRepository, Clock clock) {
        this.extensionRepository = extensionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Map<String, List<RoleExtensionRow>> readInForceByRoleName() {
        return extensionRepository.findAllInForceWithRole(LocalDateTime.now(clock)).stream()
                .collect(Collectors.groupingBy(RoleExtensionRow::roleName));
    }

    public int countExtendedPersons(List<RoleExtensionRow> roleExtensions) {
        return (int) roleExtensions.stream().map(RoleExtensionRow::personId).distinct().count();
    }

    public List<PermissionExtensionCountResponse> countAffectedByPermission(List<RoleExtensionRow> roleExtensions,
                                                                            Set<String> rolePermissionCodes) {
        return roleExtensions.stream()
                .filter(row -> (row.effect() == PersonPermissionEffect.REDUCED)
                        == rolePermissionCodes.contains(row.permissionCode()))
                .collect(Collectors.groupingBy(RoleExtensionRow::permissionCode, TreeMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(entry -> new PermissionExtensionCountResponse(entry.getKey(),
                        countExtendedPersons(entry.getValue())))
                .toList();
    }
}
