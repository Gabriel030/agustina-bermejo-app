package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentLock;
import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.events.EnrollmentPlanTransitionedEvent;
import com.red_escuela.backend.enrollment.exception.PlanMappingNotPublishedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotFoundException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionCandidateNotFoundException;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.plantransition.EnrollmentPlanTransition;
import com.red_escuela.backend.enrollment.plantransition.EnrollmentPlanTransitionItem;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionCandidate;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionResult;
import com.red_escuela.backend.enrollment.policy.EnrollmentPlanTransitionItemPolicy;
import com.red_escuela.backend.enrollment.policy.TransitionStudentFacts;
import com.red_escuela.backend.enrollment.repository.EnrollmentPlanTransitionRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.enrollment.repository.PlanTransitionCandidateRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentPlanTransitioner {

    private final EnrollmentPlanTransitionItemPolicy itemPolicy = new EnrollmentPlanTransitionItemPolicy();
    private final PlanTransitionBatchRepository batchRepository;
    private final PlanTransitionCandidateRepository candidateRepository;
    private final EnrollmentPlanTransitionRepository transitionRepository;
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final TransitionFactsReader factsReader;
    private final TransitionFactsSealer factsSealer;
    private final SubjectApprovalLookup subjectApprovalLookup;
    private final PublishedPlanMappingFinder publishedPlanMappingFinder;
    private final CurriculumPlanEnrollmentLock curriculumPlanEnrollmentLock;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public StudentPlanTransitioner(PlanTransitionBatchRepository batchRepository,
                                   PlanTransitionCandidateRepository candidateRepository,
                                   EnrollmentPlanTransitionRepository transitionRepository,
                                   ProgramEnrollmentRepository programEnrollmentRepository,
                                   TransitionFactsReader factsReader, TransitionFactsSealer factsSealer,
                                   SubjectApprovalLookup subjectApprovalLookup,
                                   PublishedPlanMappingFinder publishedPlanMappingFinder,
                                   CurriculumPlanEnrollmentLock curriculumPlanEnrollmentLock,
                                   CurrentActorFinder currentActorFinder, AuditTrail auditTrail,
                                   ApplicationEventPublisher eventPublisher, Clock clock) {
        this.batchRepository = batchRepository;
        this.candidateRepository = candidateRepository;
        this.transitionRepository = transitionRepository;
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.factsReader = factsReader;
        this.factsSealer = factsSealer;
        this.subjectApprovalLookup = subjectApprovalLookup;
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.curriculumPlanEnrollmentLock = curriculumPlanEnrollmentLock;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public Optional<PlanTransitionResult> transition(Long batchId, Long candidateId) {
        PlanTransitionBatch batch = lockBatch(batchId);
        batch.requireAppliable();
        requireBoundMappingPublished(batch);
        PlanTransitionCandidate candidate = findCandidate(batchId, candidateId);
        if (!candidate.isAwaitingApplication()) {
            return Optional.empty();
        }
        Long enrollmentId = candidate.getProgramEnrollmentId();
        ProgramEnrollment enrollment = programEnrollmentRepository.findByIdForUpdate(enrollmentId)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(enrollmentId));
        Optional<TransitionStudentFacts> facts = currentFacts(batch, enrollmentId);
        if (facts.isEmpty() || !factsSealer.seal(facts.get()).hash().equals(candidate.getFactsHash())) {
            candidate.markStale();
            candidateRepository.save(candidate);
            return Optional.of(PlanTransitionResult.SKIPPED_STALE);
        }
        move(batch, candidate, enrollment, facts.get());
        return Optional.of(PlanTransitionResult.APPLIED);
    }

    @Transactional
    public void markFailed(Long batchId, Long candidateId) {
        lockBatch(batchId);
        PlanTransitionCandidate candidate = findCandidate(batchId, candidateId);
        if (candidate.isAwaitingApplication()) {
            candidate.markFailed();
            candidateRepository.save(candidate);
        }
    }

    private void move(PlanTransitionBatch batch, PlanTransitionCandidate candidate, ProgramEnrollment enrollment,
                      TransitionStudentFacts facts) {
        Long enrollmentId = enrollment.getId();
        List<EnrollmentPlanTransitionItem> items = itemPolicy.itemsOf(facts.simulation(),
                publishedPlanMappingFinder.findItems(batch.getFromPlanId(), batch.getToPlanId()),
                subjectApprovalLookup.findHistory(enrollmentId),
                factsReader.findOpenCoursework(enrollmentId, facts.today()),
                factsReader.findOpenExamBoardSubjectIds(enrollmentId));
        CurriculumPlan targetPlan = curriculumPlanEnrollmentLock.lockOpenForNewStudents(batch.getToPlanId());
        enrollment.setPlan(targetPlan);
        programEnrollmentRepository.saveAndFlush(enrollment);
        transitionRepository.saveAndFlush(EnrollmentPlanTransition.appliedByBatch(enrollmentId, batch,
                candidate.getDecisionReason(), currentActorFinder.currentPersonId(), LocalDateTime.now(clock), items));
        candidate.markApplied();
        candidateRepository.save(candidate);
        auditTrail.record(new AuditRecord(AuditAction.ENROLLMENT_PLAN_TRANSITIONED,
                AuditEntityType.PROGRAM_ENROLLMENT, enrollmentId, "{\"planId\":" + batch.getFromPlanId() + "}",
                "{\"planId\":" + batch.getToPlanId() + ",\"batchId\":" + batch.getId() + "}",
                candidate.getDecisionReason()));
        eventPublisher.publishEvent(EnrollmentPlanTransitionedEvent.transitioned(enrollmentId,
                enrollment.getStudent().getPerson().getId(), targetPlan.getName()));
    }

    private Optional<TransitionStudentFacts> currentFacts(PlanTransitionBatch batch, Long enrollmentId) {
        return factsReader.findSource(batch.getFromPlanId(), enrollmentId)
                .map(source -> factsReader.read(
                        factsReader.contextOf(batch.getId(), batch.getFromPlanId(), batch.getToPlanId()), source));
    }

    private void requireBoundMappingPublished(PlanTransitionBatch batch) {
        publishedPlanMappingFinder.findPublishedMappingId(batch.getFromPlanId(), batch.getToPlanId())
                .filter(batch.getMappingId()::equals)
                .orElseThrow(() -> new PlanMappingNotPublishedException(batch.getFromPlanId(), batch.getToPlanId()));
    }

    private PlanTransitionBatch lockBatch(Long batchId) {
        return batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() -> new PlanTransitionBatchNotFoundException(batchId));
    }

    private PlanTransitionCandidate findCandidate(Long batchId, Long candidateId) {
        return candidateRepository.findByIdAndBatchId(candidateId, batchId)
                .orElseThrow(() -> new PlanTransitionCandidateNotFoundException(batchId, candidateId));
    }
}
