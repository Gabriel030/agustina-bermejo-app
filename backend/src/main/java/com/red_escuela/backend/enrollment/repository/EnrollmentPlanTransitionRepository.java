package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.plantransition.EnrollmentPlanTransition;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentPlanTransitionRepository extends JpaRepository<EnrollmentPlanTransition, Long> {

    List<EnrollmentPlanTransition> findByProgramEnrollmentIdOrderById(Long programEnrollmentId);
}
