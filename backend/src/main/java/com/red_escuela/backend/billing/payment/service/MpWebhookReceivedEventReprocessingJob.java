package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MpWebhookReceivedEventReprocessingJob {
    private final MpWebhookReceivedEventReprocessor reprocessor;

    public MpWebhookReceivedEventReprocessingJob(MpWebhookReceivedEventReprocessor reprocessor) {
        this.reprocessor = reprocessor;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @Scheduled(cron = "0 0/10 * * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "MpWebhookReceivedEventReprocessingJob", lockAtMostFor = "PT20M")
    public void reprocessReceivedEvents() {
        reprocessor.reprocessReceivedEvents();
    }
}
