package com.red_escuela.backend.organization.repository;

import com.red_escuela.backend.organization.entity.PersonArea;
import com.red_escuela.backend.organization.entity.PersonAreaId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PersonAreaRepository extends JpaRepository<PersonArea, PersonAreaId> {

    List<PersonArea> findByIdPersonId(Long personId);
}
