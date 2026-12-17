package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.DirectorApprovalRequestStatus;
import com.red_escuela.backend.enrollment.repository.DirectorApprovalRequestRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class PendingDirectorApprovalRequestCounter {

    private final DirectorApprovalRequestRepository repository;

    public PendingDirectorApprovalRequestCounter(DirectorApprovalRequestRepository repository) {
        this.repository = repository;
    }

    public long countRequested() {
        return repository.countByStatus(DirectorApprovalRequestStatus.REQUESTED);
    }
}
