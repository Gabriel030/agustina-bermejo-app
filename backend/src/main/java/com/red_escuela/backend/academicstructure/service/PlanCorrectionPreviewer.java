package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.PlanStudentStandingsPort;
import com.red_escuela.backend.academicstructure.api.StudentPlanStanding;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionImpact;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.util.List;

@Component
public class PlanCorrectionPreviewer {

    private final PlanStudentStandingsPort standingsPort;
    private final PlanCorrectionApplier applier;
    private final PlanStructureFingerprinter fingerprinter;
    private final EntityManager entityManager;

    public PlanCorrectionPreviewer(PlanStudentStandingsPort standingsPort, PlanCorrectionApplier applier,
            PlanStructureFingerprinter fingerprinter, EntityManager entityManager) {
        this.standingsPort = standingsPort;
        this.applier = applier;
        this.fingerprinter = fingerprinter;
        this.entityManager = entityManager;
    }

    @Transactional
    public PlanCorrectionPreviewResponse preview(Long planId, PlanCorrectionRequest request) {
        String fingerprint = fingerprinter.of(planId);
        List<StudentPlanStanding> before = standingsPort.standingsOfStudentsOfPlan(planId);
        applier.apply(planId, request);
        entityManager.flush();
        entityManager.clear();
        List<StudentPlanStanding> after = standingsPort.standingsOfStudentsOfPlan(planId);
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        PlanCorrectionImpact impact = PlanCorrectionImpact.between(before, after);
        return PlanCorrectionPreviewResponse.from(request.type(), fingerprint, impact);
    }
}
