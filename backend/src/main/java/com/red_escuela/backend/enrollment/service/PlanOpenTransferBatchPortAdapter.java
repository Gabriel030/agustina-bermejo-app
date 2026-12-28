package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.PlanOpenTransferBatchPort;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PlanOpenTransferBatchPortAdapter implements PlanOpenTransferBatchPort {

    private static final List<PlanTransitionBatchStatus> STATUSES_IN_SIGNATURE = List.of(
            PlanTransitionBatchStatus.SUBMITTED, PlanTransitionBatchStatus.APPROVED);

    private final PlanTransitionBatchRepository batchRepository;

    public PlanOpenTransferBatchPortAdapter(PlanTransitionBatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    @Override
    public boolean hasOpenTransferBatch(Long planId) {
        return batchRepository.existsOpenOfPlan(planId, STATUSES_IN_SIGNATURE);
    }
}
