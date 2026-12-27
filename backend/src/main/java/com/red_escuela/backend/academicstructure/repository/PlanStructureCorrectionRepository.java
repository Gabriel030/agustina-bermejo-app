package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.PlanStructureCorrection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlanStructureCorrectionRepository extends JpaRepository<PlanStructureCorrection, Long> {

    List<PlanStructureCorrection> findByPlanIdOrderByCreatedAtDesc(Long planId);
}
