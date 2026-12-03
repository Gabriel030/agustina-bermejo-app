package com.red_escuela.backend.academicstructure.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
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

    @Scheduled(cron = "0 1 0 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "AdoptStartedCurriculumPlanTotalsJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void adoptTotalsOfStartedPlans() {
        LocalDate today = LocalDate.now(clock);
        int adopted = adoptTotalsOfStartedPlansOn(today);
        log.info("Adopción de totales de planes iniciados finalizada: fecha={}, programas={}", today, adopted);
    }

    @EventListener(ApplicationReadyEvent.class)
    @SchedulerLock(name = "AdoptStartedCurriculumPlanTotalsJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void adoptTotalsOfStartedPlansOnStartup() {
        try {
            adoptTotalsOfStartedPlans();
        } catch (RuntimeException exception) {
            log.error("No se pudo adoptar los totales de planes iniciados al arrancar", exception);
        }
    }

    public int adoptTotalsOfStartedPlansOn(LocalDate today) {
        return curriculumPlanService.adoptTotalsOfStartedPlans(today);
    }
}
