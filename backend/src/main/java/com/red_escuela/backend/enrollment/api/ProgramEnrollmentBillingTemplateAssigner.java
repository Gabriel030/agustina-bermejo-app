package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProgramEnrollmentBillingTemplateAssigner {

    private final ProgramEnrollmentRepository programEnrollmentRepository;

    public ProgramEnrollmentBillingTemplateAssigner(ProgramEnrollmentRepository programEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
    }

    @Transactional
    public void assignCohortTemplateIfMissing(Long programEnrollmentId) {
        assignCohortTemplateIfMissing(programEnrollmentRepository.findById(programEnrollmentId).orElseThrow());
    }

    @Transactional
    public void assignCohortTemplateIfMissing(ProgramEnrollment enrollment) {
        if (enrollment.getCurrentBillingTemplateId() == null && enrollment.getProgramCohort() != null
                && enrollment.getProgramCohort().getTemplateId() != null) {
            enrollment.setCurrentBillingTemplateId(enrollment.getProgramCohort().getTemplateId());
            programEnrollmentRepository.save(enrollment);
        }
    }

    @Transactional
    public void replaceBillingTemplate(Long programEnrollmentId, Long newTemplateId) {
        ProgramEnrollment enrollment = programEnrollmentRepository.findById(programEnrollmentId).orElseThrow();
        enrollment.setCurrentBillingTemplateId(newTemplateId);
        programEnrollmentRepository.save(enrollment);
    }
}
