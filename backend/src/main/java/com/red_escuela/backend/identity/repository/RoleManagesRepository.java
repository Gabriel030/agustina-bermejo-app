package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.RoleManages;
import com.red_escuela.backend.identity.entity.RoleManagesId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleManagesRepository extends JpaRepository<RoleManages, RoleManagesId> {
}
