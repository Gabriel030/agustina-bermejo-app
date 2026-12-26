package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.RoleManages;
import com.red_escuela.backend.identity.entity.RoleManagesId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Set;

@Repository
public interface RoleManagesRepository extends JpaRepository<RoleManages, RoleManagesId> {

    @Query("""
            select target.name
            from RoleManages manages, Role actor, Role target
            where manages.id.actorRoleId = actor.id
              and manages.id.targetRoleId = target.id
              and actor.name in :actorNames""")
    Set<String> findManagedRoleNames(@Param("actorNames") Collection<String> actorNames);

    @Query("""
            select target.name
            from RoleManages manages, Role actor, Role target
            where manages.id.actorRoleId = actor.id
              and manages.id.targetRoleId = target.id
              and manages.canAssign = true
              and actor.name in :actorNames""")
    Set<String> findAssignableRoleNames(@Param("actorNames") Collection<String> actorNames);
}
