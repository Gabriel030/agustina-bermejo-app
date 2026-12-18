package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class PendingOfferingCycleCounter {

    private final AcademicOfferingCycleRepository repository;

    public PendingOfferingCycleCounter(AcademicOfferingCycleRepository repository) {
        this.repository = repository;
    }

    public long countAwaitingApproval() {
        return repository.countByStatus(AcademicOfferingCycleStatus.PENDING_APPROVAL);
    }
}
