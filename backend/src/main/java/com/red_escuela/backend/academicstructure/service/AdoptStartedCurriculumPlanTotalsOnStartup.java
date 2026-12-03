package com.red_escuela.backend.academicstructure.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class AdoptStartedCurriculumPlanTotalsOnStartup {

    private static final Logger log = LoggerFactory.getLogger(AdoptStartedCurriculumPlanTotalsOnStartup.class);

    private final AdoptStartedCurriculumPlanTotalsJob job;

    public AdoptStartedCurriculumPlanTotalsOnStartup(AdoptStartedCurriculumPlanTotalsJob job) {
        this.job = job;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void adoptTotalsOnStartup() {
        try {
            job.adoptTotalsOfStartedPlans();
        } catch (RuntimeException exception) {
            log.error("No se pudo adoptar los totales de planes iniciados al arrancar", exception);
        }
    }
}
