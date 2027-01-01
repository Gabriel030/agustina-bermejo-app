package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    Optional<RolePermission> findByRoleAndPermissionId(String role, Long permissionId);

    List<RolePermission> findByRole(String role);

    @Query("""
            select permission.code
            from RolePermission granted
            join Permission permission on permission.id = granted.permissionId
            where granted.role = :role
              and permission.module not in :exemptModules
              and not exists (
                  select 1 from RoleBasePermission base
                  where base.id.roleId = granted.roleId and base.id.permissionId = granted.permissionId)
            """)
    Set<String> findCodesGrantedBeyondBase(@Param("role") String role,
                                           @Param("exemptModules") Collection<String> exemptModules);
}
