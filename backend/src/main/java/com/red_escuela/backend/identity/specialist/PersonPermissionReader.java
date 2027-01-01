package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.PersonPermissionExtensionResponse;
import com.red_escuela.backend.identity.dto.PersonPermissionItemResponse;
import com.red_escuela.backend.identity.dto.PersonPermissionSource;
import com.red_escuela.backend.identity.dto.PersonPermissionsResponse;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PersonPermissionReader {

    private final PersonPermissionTargetResolver targetResolver;
    private final PermissionRepository permissionRepository;
    private final PersonPermissionExtensionRepository extensionRepository;
    private final PermissionSnapshotCache roleSnapshotCache;
    private final Clock clock;

    public PersonPermissionReader(PersonPermissionTargetResolver targetResolver,
                                  PermissionRepository permissionRepository,
                                  PersonPermissionExtensionRepository extensionRepository,
                                  PermissionSnapshotCache roleSnapshotCache, Clock clock) {
        this.targetResolver = targetResolver;
        this.permissionRepository = permissionRepository;
        this.extensionRepository = extensionRepository;
        this.roleSnapshotCache = roleSnapshotCache;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PersonPermissionsResponse readEffectivePermissions(Long personId, String roleName) {
        Person person = targetResolver.findVisiblePerson(personId);
        Role role = targetResolver.findHeldRole(person, roleName);
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Long, PersonPermissionExtension> inForce = extensionRepository
                .findByPersonIdAndRoleIdAndRevokedAtIsNull(personId, role.getId()).stream()
                .filter(extension -> extension.getExpiresAt() == null || extension.getExpiresAt().isAfter(now))
                .collect(Collectors.toMap(PersonPermissionExtension::getPermissionId, Function.identity()));
        Set<String> rolePermissions = roleSnapshotCache.current().permissionsOf(role.getName());
        List<PersonPermissionItemResponse> items = permissionRepository.findAll().stream()
                .filter(permission -> rolePermissions.contains(permission.getCode())
                        || inForce.containsKey(permission.getId()))
                .sorted(Comparator.comparing(Permission::getCode))
                .map(permission -> toItem(permission, role, inForce.get(permission.getId())))
                .toList();
        return new PersonPermissionsResponse(role.getName(), items);
    }

    private PersonPermissionItemResponse toItem(Permission permission, Role role, PersonPermissionExtension extension) {
        return new PersonPermissionItemResponse(permission.getCode(), permission.getModule(),
                permission.getDescription(), permission.isSensitive(), sourceOf(extension),
                extension == null ? null : new PersonPermissionExtensionResponse(extension.getId(), role.getName(),
                        permission.getCode(), extension.getEffect(), extension.getReason(), extension.getGrantedBy(),
                        extension.getGrantedAt(), extension.getExpiresAt()));
    }

    private PersonPermissionSource sourceOf(PersonPermissionExtension extension) {
        if (extension == null) {
            return PersonPermissionSource.ROLE;
        }
        return extension.getEffect() == PersonPermissionEffect.ADDED
                ? PersonPermissionSource.ADDED : PersonPermissionSource.REDUCED;
    }
}
