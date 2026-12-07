package com.red_escuela.backend.identity.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PreceptorCoverageExpiryJob {

    private final NotifyExpiredPreceptorCoveragesTransaction notifyExpiredPreceptorCoveragesTransaction;

    public PreceptorCoverageExpiryJob(NotifyExpiredPreceptorCoveragesTransaction notifyExpiredPreceptorCoveragesTransaction) {
        this.notifyExpiredPreceptorCoveragesTransaction = notifyExpiredPreceptorCoveragesTransaction;
    }

    @Scheduled(cron = "0 15 6 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "PreceptorCoverageExpiryJob", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public void run() {
        notifyExpiredPreceptorCoveragesTransaction.notifyExpiredCoverages();
    }
}
