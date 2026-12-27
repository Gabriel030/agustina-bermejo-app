package com.red_escuela.backend.platform.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InstanceSampleSummaryJob {

    private final InstanceSampleSummarizer summarizer;
    private final Clock clock;

    public InstanceSampleSummaryJob(InstanceSampleSummarizer summarizer, Clock clock) {
        this.summarizer = summarizer;
        this.clock = clock;
    }

    @Scheduled(cron = "0 5 * * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "InstanceSampleSummaryJob", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public void run() {
        summarizer.summarize(LocalDateTime.now(clock));
    }
}
