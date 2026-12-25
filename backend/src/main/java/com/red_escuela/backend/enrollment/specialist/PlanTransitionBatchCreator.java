package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanFinder;
import com.red_escuela.backend.academicstructure.api.CurriculumPlanView;
import com.red_escuela.backend.academicstructure.api.PublishedPlanMappingFinder;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatch;
import com.red_escuela.backend.enrollment.exception.PlanMappingNotPublishedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionPlansMismatchException;
import com.red_escuela.backend.enrollment.repository.PlanTransitionBatchRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanTransitionBatchCreator {

    private final PlanTransitionBatchRepository batchRepository;
    private final CurriculumPlanFinder curriculumPlanFinder;
    private final PublishedPlanMappingFinder publishedPlanMappingFinder;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public PlanTransitionBatchCreator(PlanTransitionBatchRepository batchRepository,
                                      CurriculumPlanFinder curriculumPlanFinder,
                                      PublishedPlanMappingFinder publishedPlanMappingFinder,
                                      CurrentActorFinder currentActorFinder, Clock clock) {
        this.batchRepository = batchRepository;
        this.curriculumPlanFinder = curriculumPlanFinder;
        this.publishedPlanMappingFinder = publishedPlanMappingFinder;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public Long create(Long fromPlanId, Long toPlanId, String notes) {
        return createOnBehalfOf(currentActorFinder.currentPersonId(), fromPlanId, toPlanId, notes);
    }

    @Transactional
    public Long createOnBehalfOf(Long createdById, Long fromPlanId, Long toPlanId, String notes) {
        requireConsecutivePlansOfTheSameProgram(fromPlanId, toPlanId);
        Long mappingId = publishedPlanMappingFinder.findPublishedMappingId(fromPlanId, toPlanId)
                .orElseThrow(() -> new PlanMappingNotPublishedException(fromPlanId, toPlanId));
        PlanTransitionBatch batch = PlanTransitionBatch.draft(fromPlanId, toPlanId, mappingId,
                createdById, LocalDateTime.now(clock), notes);
        return batchRepository.saveAndFlush(batch).getId();
    }

    private void requireConsecutivePlansOfTheSameProgram(Long fromPlanId, Long toPlanId) {
        if (fromPlanId.equals(toPlanId)) {
            throw new PlanTransitionPlansMismatchException(fromPlanId, toPlanId);
        }
        CurriculumPlanView fromPlan = curriculumPlanFinder.findOrThrow(fromPlanId);
        CurriculumPlanView toPlan = curriculumPlanFinder.findOrThrow(toPlanId);
        boolean sameProgram = fromPlan.programId().equals(toPlan.programId());
        boolean consecutive = toPlan.versionNumber() == fromPlan.versionNumber() + 1;
        if (!sameProgram || !consecutive) {
            throw new PlanTransitionPlansMismatchException(fromPlanId, toPlanId);
        }
    }
}
