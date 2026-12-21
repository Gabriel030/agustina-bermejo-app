package com.red_escuela.backend.crm.collection.job;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.crm.collection.usecase.FlagBrokenPaymentPromisesUseCase;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BrokenPaymentPromiseJob {

    private final FlagBrokenPaymentPromisesUseCase flagBrokenPaymentPromisesUseCase;

    public BrokenPaymentPromiseJob(FlagBrokenPaymentPromisesUseCase flagBrokenPaymentPromisesUseCase) {
        this.flagBrokenPaymentPromisesUseCase = flagBrokenPaymentPromisesUseCase;
    }

    @RequiresModule(RequiresModule.CRM_COLLECTION)
    @Scheduled(cron = "0 25 4 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "BrokenPaymentPromiseJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        flagBrokenPaymentPromisesUseCase.flagBrokenPaymentPromises();
    }
}
