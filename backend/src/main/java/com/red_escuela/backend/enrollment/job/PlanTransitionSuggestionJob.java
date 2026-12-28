package com.red_escuela.backend.enrollment.job;

import com.red_escuela.backend.enrollment.usecase.plantransition.SuggestPlanTransitionBatchesUseCase;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PlanTransitionSuggestionJob {

    private final SuggestPlanTransitionBatchesUseCase suggestPlanTransitionBatchesUseCase;

    public PlanTransitionSuggestionJob(SuggestPlanTransitionBatchesUseCase suggestPlanTransitionBatchesUseCase) {
        this.suggestPlanTransitionBatchesUseCase = suggestPlanTransitionBatchesUseCase;
    }

    @Scheduled(cron = "0 30 6 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "PlanTransitionSuggestionJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();
    }
}
