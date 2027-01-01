package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class AdmissionApplicationReinstatement {

    public record ExpiredAdmission(Long applicationId, Long studentId, Long programId, Long programCohortId, Long cancelledInvoiceId) {
    }

    private final ProgramEnrollmentApplicationRepository applicationRepository;

    public AdmissionApplicationReinstatement(ProgramEnrollmentApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpiredAdmission> findExpiredAdmissionsPayableOn(Long studentId, LocalDate paidOn) {
        return applicationRepository.findExpiredAdmissionsPayableOn(studentId, paidOn).stream()
                .map(application -> new ExpiredAdmission(application.getId(), application.getStudent().getId(), application.getProgram().getId(),
                        application.getProgramCohort().getId(), application.getAdmissionInvoiceId()))
                .toList();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lockIfStillExpired(Long applicationId) {
        return applicationRepository.findLockedById(applicationId)
                .filter(application -> application.getStatus() == ProgramEnrollmentApplicationStatus.EXPIRED)
                .isPresent();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reopen(Long applicationId, Long admissionInvoiceId) {
        if (!applicationRepository.findLockedById(applicationId).orElseThrow().reopenIfExpired(admissionInvoiceId)) {
            throw new IllegalStateException("The admission application is no longer expired: " + applicationId);
        }
    }
}
