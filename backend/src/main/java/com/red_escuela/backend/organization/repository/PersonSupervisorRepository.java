package com.red_escuela.backend.organization.repository;

import com.red_escuela.backend.organization.entity.PersonSupervisor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PersonSupervisorRepository extends JpaRepository<PersonSupervisor, Long> {

    List<PersonSupervisor> findBySupervisorId(Long supervisorId);
}
