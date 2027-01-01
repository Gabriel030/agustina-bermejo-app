package com.red_escuela.backend.identity.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PersonPermissionExpiryScheduler {

    private final PersonPermissionExpiryJob expiryJob;

    public PersonPermissionExpiryScheduler(PersonPermissionExpiryJob expiryJob) {
        this.expiryJob = expiryJob;
    }

    @Scheduled(cron = "0 */15 * * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "PersonPermissionExpiryJob", lockAtMostFor = "PT20M", lockAtLeastFor = "PT1M")
    public void run() {
        expiryJob.archiveExpiredExtensions();
    }
}
