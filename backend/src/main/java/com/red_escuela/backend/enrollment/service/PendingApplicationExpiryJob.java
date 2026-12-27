package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import com.red_escuela.backend.shared.scheduling.ScheduledJobItemCounter;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class PendingApplicationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(PendingApplicationExpiryJob.class);
    private static final String JOB = "PendingApplicationExpiryJob";

    private final ProgramEnrollmentApplicationRepository applicationRepository;
    private final ExpirePendingApplicationTransaction expireTransaction;
    private final Clock clock;
    private final int expiryDays;
    private final ScheduledJobItemCounter itemCounter;

    public PendingApplicationExpiryJob(ProgramEnrollmentApplicationRepository applicationRepository,
                                       ExpirePendingApplicationTransaction expireTransaction, Clock clock,
                                       @Value("${app.enrollment.pending-application-expiry-days:30}") int expiryDays,
                                       ScheduledJobItemCounter itemCounter) {
        this.applicationRepository = applicationRepository;
        this.expireTransaction = expireTransaction;
        this.clock = clock;
        this.expiryDays = expiryDays;
        this.itemCounter = itemCounter;
    }

    @Scheduled(cron = "0 30 8 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "PendingApplicationExpiryJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void expirePendingApplications() {
        expireOlderThanConfiguredDays();
    }

    public int expireOlderThanConfiguredDays() {
        LocalDateTime cutoff = LocalDateTime.now(clock).minusDays(expiryDays);
        int expired = 0;
        for (Long applicationId : applicationRepository.findIdsOfPendingRequestedBefore(cutoff)) {
            try {
                if (expireTransaction.expire(applicationId, cutoff, expiryDays)) {
                    expired++;
                }
                itemCounter.success(JOB);
            } catch (RuntimeException failure) {
                itemCounter.failure(JOB);
                log.warn("Pending application {} could not be expired: {}", applicationId, failure.getClass().getSimpleName());
            }
        }
        return expired;
    }
}
