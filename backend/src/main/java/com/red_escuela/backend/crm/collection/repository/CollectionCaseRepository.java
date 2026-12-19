package com.red_escuela.backend.crm.collection.repository;

import com.red_escuela.backend.crm.collection.entity.CollectionCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CollectionCaseRepository extends JpaRepository<CollectionCase, Long> {

    Optional<CollectionCase> findByStudentId(Long studentId);

    List<CollectionCase> findByStudentIdIn(Collection<Long> studentIds);
}
