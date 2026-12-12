package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ExpirePendingApplicationTransaction {

    private final ProgramEnrollmentApplicationRepository applicationRepository;
    private final SyncProspectStageTransaction syncProspectStageTransaction;

    public ExpirePendingApplicationTransaction(ProgramEnrollmentApplicationRepository applicationRepository,
                                               SyncProspectStageTransaction syncProspectStageTransaction) {
        this.applicationRepository = applicationRepository;
        this.syncProspectStageTransaction = syncProspectStageTransaction;
    }

    @Transactional
    public boolean expire(Long applicationId, LocalDateTime cutoff, int days) {
        ProgramEnrollmentApplication application = applicationRepository.findLockedById(applicationId).orElse(null);
        if (application == null || !application.expireIfPending(cutoff)) {
            return false;
        }
        syncProspectStageTransaction.applicationExpired(application.getStudent().getPerson().getId(),
                application.getProgram().getName(), days);
        return true;
    }
}
