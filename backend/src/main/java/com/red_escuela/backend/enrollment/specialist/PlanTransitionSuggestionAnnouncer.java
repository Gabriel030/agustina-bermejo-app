package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanFinder;
import com.red_escuela.backend.enrollment.events.PlanTransitionBatchSuggestedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanTransitionSuggestionAnnouncer {

    private final CurriculumPlanFinder curriculumPlanFinder;
    private final ApplicationEventPublisher eventPublisher;

    public PlanTransitionSuggestionAnnouncer(CurriculumPlanFinder curriculumPlanFinder,
                                             ApplicationEventPublisher eventPublisher) {
        this.curriculumPlanFinder = curriculumPlanFinder;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void announce(Long batchId, Long fromPlanId, Long toPlanId, long outOfTermStudents) {
        String fromPlanName = curriculumPlanFinder.findOrThrow(fromPlanId).name();
        String toPlanName = curriculumPlanFinder.findOrThrow(toPlanId).name();
        eventPublisher.publishEvent(
                PlanTransitionBatchSuggestedEvent.suggested(batchId, fromPlanName, toPlanName, outOfTermStudents));
    }
}
