package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    long countByStatus(SubjectStatus status);

    Optional<Subject> findByName(String name);

    Optional<Subject> findByCode(String code);

    List<Subject> findByStatus(SubjectStatus status);

    Optional<Subject> findTopByOrderByCodeDesc();

    boolean existsByEvaluationSchemeId(Long evaluationSchemeId);
}
