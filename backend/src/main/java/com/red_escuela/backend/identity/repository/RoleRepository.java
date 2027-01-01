package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(String name);

    boolean existsByNameInAndTeachesTrue(Collection<String> names);

    @Query("select role.name as code, count(person) as personCount from Person person join person.roles role where person.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE group by role.name")
    List<RolePersonCount> countActivePeopleByRole();

    List<Role> findAllByOrderByDisplayOrderAscNameAsc();

    List<Role> findByAssignableAsOwnerTrue();
}
