package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.RoleBasePermission;
import com.red_escuela.backend.identity.entity.RoleBasePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleBasePermissionRepository extends JpaRepository<RoleBasePermission, RoleBasePermissionId> {
}
