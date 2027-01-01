package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.CreateRoleRequest;
import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.RoleBasePermission;
import com.red_escuela.backend.identity.entity.RoleBasePermissionId;
import com.red_escuela.backend.identity.entity.RoleManages;
import com.red_escuela.backend.identity.entity.RoleManagesId;
import com.red_escuela.backend.identity.entity.RolePermission;
import com.red_escuela.backend.identity.exception.FixedToDirectorPermissionNotEditableException;
import com.red_escuela.backend.identity.exception.InvalidRoleCodeException;
import com.red_escuela.backend.identity.exception.PermissionRoleNotEligibleException;
import com.red_escuela.backend.identity.exception.RoleAlreadyExistsException;
import com.red_escuela.backend.identity.exception.UnknownPermissionCodeException;
import com.red_escuela.backend.identity.repository.PermissionRepository;
import com.red_escuela.backend.identity.repository.RoleBasePermissionRepository;
import com.red_escuela.backend.identity.repository.RoleManagesRepository;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class RoleCreator {
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{2,29}$");
    private static final int CODE_MAX_LENGTH = 30;

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RoleBasePermissionRepository roleBasePermissionRepository;
    private final RoleManagesRepository roleManagesRepository;
    private final RoleFinder roleFinder;
    private final RolePermissionValidator validator;
    private final IdentityAuditRecorder auditRecorder;
    private final PermissionSnapshotInvalidator snapshotInvalidator;

    public RoleCreator(RoleRepository roleRepository, PermissionRepository permissionRepository,
                       RolePermissionRepository rolePermissionRepository,
                       RoleBasePermissionRepository roleBasePermissionRepository,
                       RoleManagesRepository roleManagesRepository, RoleFinder roleFinder,
                       RolePermissionValidator validator, IdentityAuditRecorder auditRecorder,
                       PermissionSnapshotInvalidator snapshotInvalidator) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.roleBasePermissionRepository = roleBasePermissionRepository;
        this.roleManagesRepository = roleManagesRepository;
        this.roleFinder = roleFinder;
        this.validator = validator;
        this.auditRecorder = auditRecorder;
        this.snapshotInvalidator = snapshotInvalidator;
    }

    @Transactional
    public Role create(CreateRoleRequest request) {
        String label = request.label().trim();
        String code = resolveCode(request.code(), label);
        requireUnused(code, label);
        Optional<Role> source = Optional.ofNullable(request.copyFromRole()).map(roleFinder::findByCode);
        Map<String, Permission> permissionByCode = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getCode, Function.identity()));
        List<Permission> copied = source.map(this::copyablePermissions).orElse(List.of());
        List<Permission> chosen = Optional.ofNullable(request.permissionCodes())
                .map(codes -> codes.stream().sorted().map(permissionCode -> find(permissionByCode, permissionCode)).toList())
                .orElse(copied);
        Role role = roleRepository.saveAndFlush(build(request, code, label, source, chosen));
        validator.requireEligible(chosen, role);
        validator.requireEligible(copied, role);
        validator.requireSensitiveConfirmation(chosen, request.sensitiveConfirmed());
        grant(role, chosen, copied);
        allowDirectorToAssign(role);
        auditRecorder.recordRoleCreated(role, source.map(Role::getName).orElse(null), chosen.size(), request.reason());
        snapshotInvalidator.invalidateAfterCommit();
        return role;
    }

    private String resolveCode(String requested, String label) {
        String code = Optional.ofNullable(requested).filter(value -> !value.isBlank()).orElseGet(() -> deriveCode(label));
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new InvalidRoleCodeException(code);
        }
        return code;
    }

    private static String deriveCode(String label) {
        String code = Normalizer.normalize(label, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return code.substring(0, Math.min(code.length(), CODE_MAX_LENGTH)).replaceAll("_+$", "");
    }

    private void requireUnused(String code, String label) {
        boolean taken = roleRepository.findAll().stream()
                .anyMatch(role -> role.getName().equals(code) || role.getLabel().equalsIgnoreCase(label));
        if (taken) {
            throw new RoleAlreadyExistsException(label);
        }
    }

    private List<Permission> copyablePermissions(Role source) {
        List<Long> ids = rolePermissionRepository.findByRole(source.getName()).stream()
                .map(RolePermission::getPermissionId)
                .toList();
        return permissionRepository.findAllById(ids).stream()
                .filter(permission -> !permission.isFixedToDirector())
                .toList();
    }

    private static Permission find(Map<String, Permission> permissionByCode, String code) {
        Permission permission = permissionByCode.get(code);
        if (permission == null) {
            throw new UnknownPermissionCodeException(code);
        }
        if (permission.isFixedToDirector()) {
            throw new FixedToDirectorPermissionNotEditableException(code);
        }
        return permission;
    }

    private Role build(CreateRoleRequest request, String code, String label, Optional<Role> source,
                       List<Permission> chosen) {
        Role role = new Role();
        role.setName(code);
        role.setLabel(label);
        role.setDescription(request.description());
        role.setStaff(true);
        role.setTeaches(Optional.ofNullable(request.teaches()).orElseGet(() -> source.map(Role::isTeaches).orElse(false)));
        role.setAdmitsPreceptorAssignment(Optional.ofNullable(request.admitsPreceptorAssignment())
                .orElseGet(() -> source.map(Role::isAdmitsPreceptorAssignment).orElse(false)));
        role.setAssignableAsOwner(Optional.ofNullable(request.assignableAsOwner())
                .orElseGet(() -> source.map(Role::isAssignableAsOwner).orElse(false)));
        role.setMoneyAccess(Optional.ofNullable(request.moneyAccess()).orElseGet(() -> requiredMoneyAccess(code, chosen)));
        role.setDisplayOrder(roleRepository.findAll().stream().mapToInt(Role::getDisplayOrder).max().orElse(0) + 1);
        return role;
    }

    private static MoneyAccess requiredMoneyAccess(String code, List<Permission> permissions) {
        for (MoneyAccess access : MoneyAccess.values()) {
            Role candidate = new Role();
            candidate.setStaff(true);
            candidate.setMoneyAccess(access);
            if (permissions.stream().allMatch(permission -> PermissionRoleEligibility.isEligible(permission, candidate))) {
                return access;
            }
        }
        throw new PermissionRoleNotEligibleException(permissions.getFirst().getCode(), code);
    }

    private void grant(Role role, List<Permission> effective, List<Permission> base) {
        rolePermissionRepository.saveAll(effective.stream()
                .map(permission -> RolePermission.builder()
                        .role(role.getName()).roleId(role.getId()).permissionId(permission.getId()).build())
                .toList());
        roleBasePermissionRepository.saveAll(base.stream()
                .map(permission -> new RoleBasePermission(new RoleBasePermissionId(role.getId(), permission.getId())))
                .toList());
    }

    private void allowDirectorToAssign(Role role) {
        Role director = roleFinder.findByCode(PermissionGridRoles.DIRECTOR);
        roleManagesRepository.save(new RoleManages(new RoleManagesId(director.getId(), role.getId()), true));
    }
}
