package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReceiptProtectionExpiryAlertJob {
    private final ReceiptProtectionExpiryAlerter alerter;

    public ReceiptProtectionExpiryAlertJob(ReceiptProtectionExpiryAlerter alerter) {
        this.alerter = alerter;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @Scheduled(cron = "0 0 9 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "ReceiptProtectionExpiryAlertJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void alertExpiringProtections() {
        alerter.alertExpiringProtections();
    }
}
