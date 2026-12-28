package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.PlanOpenTransferBatchPort;
import com.red_escuela.backend.academicstructure.api.PlanStudentStandingsPort;
import com.red_escuela.backend.academicstructure.api.StudentPlanStanding;
import com.red_escuela.backend.academicstructure.api.PlanCorrectionImpact;
import com.red_escuela.backend.academicstructure.api.PlanCorrectionImpact.StudentImpact;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionConfirmResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.entity.PlanStructureCorrection;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionInvalidException;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionStalePreviewException;
import com.red_escuela.backend.academicstructure.exception.PlanHasOpenTransferBatchException;
import com.red_escuela.backend.academicstructure.repository.PlanStructureCorrectionRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

@Component
public class PlanCorrectionConfirmer {

    static final int MINIMUM_REASON_LENGTH = 10;

    private final PlanStudentStandingsPort standingsPort;
    private final PlanOpenTransferBatchPort openTransferBatchPort;
    private final PlanCorrectionApplier applier;
    private final PlanStructureFingerprinter fingerprinter;
    private final PlanStructureCorrectionRepository correctionRepository;
    private final CurrentActorFinder currentActorFinder;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;
    private final PlanCorrectionAnnouncer announcer;
    private final Clock clock;

    public PlanCorrectionConfirmer(PlanStudentStandingsPort standingsPort,
            PlanOpenTransferBatchPort openTransferBatchPort, PlanCorrectionApplier applier,
            PlanStructureFingerprinter fingerprinter, PlanStructureCorrectionRepository correctionRepository,
            CurrentActorFinder currentActorFinder, ObjectMapper objectMapper, EntityManager entityManager,
            PlanCorrectionAnnouncer announcer, Clock clock) {
        this.standingsPort = standingsPort;
        this.openTransferBatchPort = openTransferBatchPort;
        this.applier = applier;
        this.fingerprinter = fingerprinter;
        this.correctionRepository = correctionRepository;
        this.currentActorFinder = currentActorFinder;
        this.objectMapper = objectMapper;
        this.entityManager = entityManager;
        this.announcer = announcer;
        this.clock = clock;
    }

    @Transactional
    public PlanCorrectionConfirmResponse confirm(Long planId, PlanCorrectionRequest request) {
        String reason = validReason(request.reason());
        if (!fingerprinter.of(planId).equals(request.fingerprint())) {
            throw new PlanCorrectionStalePreviewException(planId);
        }
        if (openTransferBatchPort.hasOpenTransferBatch(planId)) {
            throw new PlanHasOpenTransferBatchException(planId);
        }
        List<StudentPlanStanding> before = standingsPort.standingsOfStudentsOfPlan(planId);
        applier.apply(planId, request);
        entityManager.flush();
        entityManager.clear();
        List<StudentPlanStanding> after = standingsPort.standingsOfStudentsOfPlan(planId);
        PlanCorrectionImpact impact = PlanCorrectionImpact.between(before, after);
        PlanStructureCorrection correction = correctionRepository.save(PlanStructureCorrection.builder()
                .planId(planId)
                .actorPersonId(currentActorFinder.currentPersonId())
                .reason(reason)
                .correctionType(request.type())
                .hardens(request.type().hardens())
                .fingerprint(request.fingerprint())
                .changeJson(objectMapper.writeValueAsString(request))
                .canNowEnrollCount(impact.canNowEnroll().size())
                .nowFailingCount(impact.nowFailing().size())
                .graduationBrokenCount(impact.graduationBroken().size())
                .affectedEnrollmentIds(objectMapper.writeValueAsString(affectedEnrollmentIds(impact)))
                .createdAt(LocalDateTime.now(clock))
                .build());
        announcer.announce(correction.getId(), planId, request.type(), impact);
        return PlanCorrectionConfirmResponse.of(correction, fingerprinter.of(planId));
    }

    private static String validReason(String reason) {
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.length() < MINIMUM_REASON_LENGTH) {
            throw PlanCorrectionInvalidException.reasonTooShort(MINIMUM_REASON_LENGTH);
        }
        return trimmed;
    }

    private static List<Long> affectedEnrollmentIds(PlanCorrectionImpact impact) {
        return Stream.of(impact.canNowEnroll(), impact.nowFailing(), impact.graduationBroken())
                .flatMap(List::stream)
                .map(StudentImpact::programEnrollmentId)
                .distinct()
                .sorted()
                .toList();
    }
}
