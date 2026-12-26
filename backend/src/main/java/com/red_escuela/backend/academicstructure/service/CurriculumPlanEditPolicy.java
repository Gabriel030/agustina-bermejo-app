package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanLockedException;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.domain.PlanEditMode;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import org.springframework.stereotype.Component;

@Component
public class CurriculumPlanEditPolicy {

    private final CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private final CurriculumPlanRepository curriculumPlanRepository;

    public CurriculumPlanEditPolicy(CurriculumPlanEnrollmentActivityPort enrollmentActivityPort,
                                    CurriculumPlanRepository curriculumPlanRepository) {
        this.enrollmentActivityPort = enrollmentActivityPort;
        this.curriculumPlanRepository = curriculumPlanRepository;
    }

    public CurriculumPlan lockEditableStructureOf(Long planId) {
        return lockEditableStructureOf(planId, PlanEditMode.REGULAR);
    }

    public CurriculumPlan lockEditableStructureOf(Long planId, PlanEditMode mode) {
        CurriculumPlan plan = curriculumPlanRepository.findByIdForUpdate(planId)
                .orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
        boolean locked = mode == PlanEditMode.REGULAR && !plan.isDraft()
                && enrollmentActivityPort.hasEnrolledStudentsInPlan(plan.getId());
        if (locked) {
            throw new CurriculumPlanLockedException(plan.getId());
        }
        return plan;
    }
}
