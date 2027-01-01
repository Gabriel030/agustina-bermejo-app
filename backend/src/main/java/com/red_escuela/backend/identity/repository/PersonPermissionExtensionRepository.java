package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PersonPermissionExtensionRepository extends JpaRepository<PersonPermissionExtension, Long> {

    List<PersonPermissionExtension> findByPersonIdAndRevokedAtIsNull(Long personId);

    List<PersonPermissionExtension> findByPersonIdAndRoleIdAndRevokedAtIsNull(Long personId, Long roleId);

    List<PersonPermissionExtension> findByPersonIdAndRoleIdInAndRevokedAtIsNull(Long personId, Collection<Long> roleIds);

    Optional<PersonPermissionExtension> findByPersonIdAndRoleIdAndPermissionIdAndRevokedAtIsNull(Long personId, Long roleId,
                                                                                               Long permissionId);

    List<PersonPermissionExtension> findByRevokedAtIsNullAndExpiresAtLessThanEqual(LocalDateTime moment);

    record InForceExtensionRow(String permissionCode, PersonPermissionEffect effect, LocalDateTime expiresAt) {
    }

    record InForceHolderRow(Long personId, String roleName) {
    }

    @Query("""
            select new com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository$InForceExtensionRow(
                permission.code, extension.effect, extension.expiresAt)
            from PersonPermissionExtension extension, Permission permission, Role role
            where extension.permissionId = permission.id
              and extension.roleId = role.id
              and extension.personId = :personId
              and role.name = :roleName
              and extension.revokedAt is null
              and (extension.expiresAt is null or extension.expiresAt > :now)
            """)
    List<InForceExtensionRow> findInForceByPersonAndRole(@Param("personId") Long personId,
                                                         @Param("roleName") String roleName,
                                                         @Param("now") LocalDateTime now);

    @Query("""
            select new com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository$InForceHolderRow(
                extension.personId, role.name)
            from PersonPermissionExtension extension, Permission permission, Role role
            where extension.permissionId = permission.id
              and extension.roleId = role.id
              and permission.code = :permissionCode
              and extension.effect = :effect
              and extension.revokedAt is null
              and (extension.expiresAt is null or extension.expiresAt > :now)
            """)
    List<InForceHolderRow> findInForceHoldersByPermission(@Param("permissionCode") String permissionCode,
                                                          @Param("effect") PersonPermissionEffect effect,
                                                          @Param("now") LocalDateTime now);

    List<PersonPermissionExtension> findByRoleIdAndPermissionIdInAndEffectAndRevokedAtIsNull(
            Long roleId, Collection<Long> permissionIds, PersonPermissionEffect effect);

    record RoleExtensionRow(Long personId, String roleName, String permissionCode, PersonPermissionEffect effect) {
    }

    @Query("""
            select new com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository$RoleExtensionRow(
                extension.personId, role.name, permission.code, extension.effect)
            from PersonPermissionExtension extension, Permission permission, Role role
            where extension.permissionId = permission.id
              and extension.roleId = role.id
              and extension.revokedAt is null
              and (extension.expiresAt is null or extension.expiresAt > :now)
            """)
    List<RoleExtensionRow> findAllInForceWithRole(@Param("now") LocalDateTime now);

    void deleteByRoleId(Long roleId);
}
