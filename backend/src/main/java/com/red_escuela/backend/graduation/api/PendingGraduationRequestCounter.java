package com.red_escuela.backend.graduation.api;

import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.graduation.repository.GraduationRequestRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class PendingGraduationRequestCounter {

    private final GraduationRequestRepository repository;

    public PendingGraduationRequestCounter(GraduationRequestRepository repository) {
        this.repository = repository;
    }

    public long countAwaitingDirectorApproval() {
        return repository.countByStatus(GraduationRequestStatus.ADMIN_VERIFIED);
    }
}
