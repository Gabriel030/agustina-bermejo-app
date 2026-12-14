package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CurriculumPlanIntermediateTitleRepository extends JpaRepository<CurriculumPlanIntermediateTitle, Long> {

    List<CurriculumPlanIntermediateTitle> findByPlanIdAndActiveTrueOrderById(Long planId);

    Optional<CurriculumPlanIntermediateTitle> findByIdAndPlanIdAndActiveTrue(Long id, Long planId);
}
