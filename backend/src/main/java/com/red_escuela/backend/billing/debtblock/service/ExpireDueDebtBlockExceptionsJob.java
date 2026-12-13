package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpireDueDebtBlockExceptionsJob {

    private final DebtBlockExceptionExpirer expirer;

    public ExpireDueDebtBlockExceptionsJob(DebtBlockExceptionExpirer expirer) {
        this.expirer = expirer;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @Scheduled(cron = "0 25 0 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "ExpireDueDebtBlockExceptionsJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void expireDueExceptions() {
        expirer.expireDue();
    }
}
