package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.GrantPersonPermissionRequest;
import com.red_escuela.backend.identity.dto.PersonPermissionExtensionResponse;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonPermissionConfirmationRequiredException;
import com.red_escuela.backend.identity.exception.PersonPermissionExpiryNotFutureException;
import com.red_escuela.backend.identity.exception.PersonPermissionExpiryRequiredException;
import com.red_escuela.backend.identity.exception.PersonPermissionExtensionAlreadyExistsException;
import com.red_escuela.backend.identity.exception.PersonPermissionNotExtendableException;
import com.red_escuela.backend.identity.exception.PersonPermissionNotHeldByActorException;
import com.red_escuela.backend.identity.exception.PersonPermissionRedundantException;
import com.red_escuela.backend.identity.exception.PersonPermissionTargetInactiveException;
import com.red_escuela.backend.identity.exception.UnknownPermissionCodeException;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;

@Component
public class PersonPermissionExtender {

    private static final Set<String> FIXED_TO_TOP_ROLE = Set.of("identity.manage_roles", "identity.assign_roles",
            "identity.manage_permission_grid", "identity.manage_person_permissions");
    private static final String MONEY_MODULE = "billing";
    private static final String DATA_SCOPE_SUFFIX = "_all";

    private final PersonPermissionTargetResolver targetResolver;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PersonPermissionExtensionRepository extensionRepository;
    private final PersonPermissionArchiver archiver;
    private final IdentityAuditRecorder auditRecorder;
    private final PersonPermissionCacheInvalidator cacheInvalidator;
    private final PermissionSnapshotCache roleSnapshotCache;
    private final Clock clock;

    public PersonPermissionExtender(PersonPermissionTargetResolver targetResolver,
                                    PermissionRepository permissionRepository,
                                    RolePermissionRepository rolePermissionRepository,
                                    PersonPermissionExtensionRepository extensionRepository,
                                    PersonPermissionArchiver archiver, IdentityAuditRecorder auditRecorder,
                                    PersonPermissionCacheInvalidator cacheInvalidator,
                                    PermissionSnapshotCache roleSnapshotCache, Clock clock) {
        this.targetResolver = targetResolver;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.extensionRepository = extensionRepository;
        this.archiver = archiver;
        this.auditRecorder = auditRecorder;
        this.cacheInvalidator = cacheInvalidator;
        this.roleSnapshotCache = roleSnapshotCache;
        this.clock = clock;
    }

    @Transactional
    public PersonPermissionExtensionResponse grantExtension(Long personId, GrantPersonPermissionRequest request) {
        Person person = targetResolver.lockEditablePerson(personId);
        Role role = targetResolver.findEditableRole(person, request.role());
        requireActive(person);
        Permission permission = permissionRepository.findByCode(request.permission())
                .orElseThrow(() -> new UnknownPermissionCodeException(request.permission()));
        requireExtendable(permission, request.effect());
        if (request.effect() == PersonPermissionEffect.ADDED) {
            requireHeldByActor(permission);
        }
        requireChangesRole(permission, role, request.effect());
        requireSafeguards(permission, request);
        replaceExpired(personId, role, permission);

        PersonPermissionExtension extension = extensionRepository.save(PersonPermissionExtension.builder()
                .personId(personId)
                .roleId(role.getId())
                .permissionId(permission.getId())
                .effect(request.effect())
                .reason(request.reason())
                .grantedBy(targetResolver.currentActorId())
                .grantedAt(LocalDateTime.now(clock))
                .expiresAt(request.expiresAt())
                .build());
        auditRecorder.recordPersonPermissionGranted(personId, permission.getCode(), role.getName(), request.effect(),
                request.reason());
        if (permission.isSensitive()) {
            auditRecorder.recordPermissionSensitiveChanged(permission.getId(), permission.getCode(), role.getName(),
                    request.effect() == PersonPermissionEffect.ADDED, request.reason());
        }
        cacheInvalidator.invalidateAfterCommit(personId);
        return new PersonPermissionExtensionResponse(extension.getId(), role.getName(), permission.getCode(),
                extension.getEffect(), extension.getReason(), extension.getGrantedBy(), extension.getGrantedAt(),
                extension.getExpiresAt());
    }

    private void requireActive(Person person) {
        if (person.getStatus() == StatusType.INACTIVE || person.getStatus() == StatusType.DELETED) {
            throw new PersonPermissionTargetInactiveException();
        }
    }

    private void requireExtendable(Permission permission, PersonPermissionEffect effect) {
        boolean fixed = permission.isDirectorIrrevocable() || FIXED_TO_TOP_ROLE.contains(permission.getCode())
                || effect == PersonPermissionEffect.ADDED && permission.isFixedToDirector();
        if (fixed) {
            throw new PersonPermissionNotExtendableException(permission.getCode());
        }
    }

    private void requireHeldByActor(Permission permission) {
        PermissionSnapshot snapshot = roleSnapshotCache.current();
        boolean held = AuthenticatedRoles.namesOf(SecurityContextHolder.getContext().getAuthentication()).stream()
                .anyMatch(actorRole -> snapshot.grants(actorRole, permission.getCode()));
        if (!held) {
            throw new PersonPermissionNotHeldByActorException(permission.getCode());
        }
    }

    private void requireChangesRole(Permission permission, Role role, PersonPermissionEffect effect) {
        boolean grantedByRole = rolePermissionRepository
                .findByRoleAndPermissionId(role.getName(), permission.getId())
                .isPresent();
        if (grantedByRole == (effect == PersonPermissionEffect.ADDED)) {
            throw new PersonPermissionRedundantException(permission.getCode(), role.getName());
        }
    }

    private void requireSafeguards(Permission permission, GrantPersonPermissionRequest request) {
        LocalDateTime expiresAt = request.expiresAt();
        if (expiresAt != null && !expiresAt.isAfter(LocalDateTime.now(clock))) {
            throw new PersonPermissionExpiryNotFutureException();
        }
        boolean adding = request.effect() == PersonPermissionEffect.ADDED;
        boolean money = adding && MONEY_MODULE.equals(permission.getModule());
        if (money && expiresAt == null) {
            throw new PersonPermissionExpiryRequiredException(permission.getCode());
        }
        boolean needsConfirmation = permission.isSensitive() || money
                || adding && permission.getCode().endsWith(DATA_SCOPE_SUFFIX);
        if (needsConfirmation && !Boolean.TRUE.equals(request.sensitiveConfirmed())) {
            throw new PersonPermissionConfirmationRequiredException(permission.getCode());
        }
    }

    private void replaceExpired(Long personId, Role role, Permission permission) {
        extensionRepository
                .findByPersonIdAndRoleIdAndPermissionIdAndRevokedAtIsNull(personId, role.getId(), permission.getId())
                .ifPresent(existing -> {
                    if (!archiver.isExpired(existing)) {
                        throw new PersonPermissionExtensionAlreadyExistsException(permission.getCode());
                    }
                    archiver.archiveExpired(existing);
                });
    }
}
