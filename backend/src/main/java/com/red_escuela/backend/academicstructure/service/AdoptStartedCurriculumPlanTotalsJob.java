package com.red_escuela.backend.academicstructure.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class AdoptStartedCurriculumPlanTotalsJob {

    private static final Logger log = LoggerFactory.getLogger(AdoptStartedCurriculumPlanTotalsJob.class);

    private final CurriculumPlanService curriculumPlanService;
    private final Clock clock;

    public AdoptStartedCurriculumPlanTotalsJob(CurriculumPlanService curriculumPlanService,
                                               Clock clock) {
        this.curriculumPlanService = curriculumPlanService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 10 0 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "AdoptStartedCurriculumPlanTotalsJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void adoptTotalsOfStartedPlans() {
        LocalDate today = LocalDate.now(clock);
        int adopted = adoptTotalsOfStartedPlansOn(today);
        log.info("Adopción de totales de planes iniciados finalizada: fecha={}, programas={}", today, adopted);
    }

    public int adoptTotalsOfStartedPlansOn(LocalDate today) {
        return curriculumPlanService.adoptTotalsOfStartedPlans(today);
    }
}
