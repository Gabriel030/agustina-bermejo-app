package com.red_escuela.backend.crm.offer.job;

import com.red_escuela.backend.crm.offer.usecase.ExpireDiscountOffersUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpireDiscountOffersJob {

    private final ExpireDiscountOffersUseCase expireDiscountOffersUseCase;

    public ExpireDiscountOffersJob(ExpireDiscountOffersUseCase expireDiscountOffersUseCase) {
        this.expireDiscountOffersUseCase = expireDiscountOffersUseCase;
    }

    @RequiresModule(RequiresModule.CRM)
    @Scheduled(cron = "0 40 4 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "ExpireDiscountOffersJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        expireDiscountOffersUseCase.expireDiscountOffers();
    }
}
