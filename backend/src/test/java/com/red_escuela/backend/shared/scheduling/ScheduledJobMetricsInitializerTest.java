package com.red_escuela.backend.shared.scheduling;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduledJobMetricsInitializerTest {

    private static final Instant START = Instant.parse("2026-12-19T12:00:00Z");

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Beans.class)
            .withPropertyValues("app.timezone=UTC");

    @Test
    void everyLockedScheduledJobPublishesALastSuccessGaugeAtStartup() {
        runner.run(context -> {
            MeterRegistry registry = context.getBean(MeterRegistry.class);

            assertThat(registry.get(ScheduledJobRunRecorder.LAST_SUCCESS_METER).tag("job", "DailyJob").gauge().value())
                    .isEqualTo((double) START.getEpochSecond());
            assertThat(registry.get(ScheduledJobRunRecorder.LAST_SUCCESS_METER).tag("job", "FrequentJob").gauge().value())
                    .isEqualTo((double) START.getEpochSecond());
        });
    }

    @Test
    void theExpectedIntervalComesFromTheScheduleOfEachJob() {
        runner.run(context -> {
            MeterRegistry registry = context.getBean(MeterRegistry.class);

            assertThat(registry.get(ScheduledJobRunRecorder.EXPECTED_INTERVAL_METER).tag("job", "DailyJob").gauge().value()).isEqualTo(86400.0);
            assertThat(registry.get(ScheduledJobRunRecorder.EXPECTED_INTERVAL_METER).tag("job", "FrequentJob").gauge().value()).isEqualTo(300.0);
        });
    }

    @Test
    void aScheduledMethodWithoutALockIsNotRegistered() {
        runner.run(context -> {
            MeterRegistry registry = context.getBean(MeterRegistry.class);

            assertThat(registry.find(ScheduledJobRunRecorder.LAST_SUCCESS_METER).tag("job", "UnlockedSweep").gauge()).isNull();
        });
    }

    @Test
    void aSuccessfulRunAfterStartupAdvancesTheGaugeAndKeepsASingleSeries() {
        runner.run(context -> {
            MeterRegistry registry = context.getBean(MeterRegistry.class);
            ScheduledJobRunRecorder recorder = context.getBean(ScheduledJobRunRecorder.class);

            recorder.recordSuccess("DailyJob", java.time.Duration.ofMillis(5));

            assertThat(registry.find(ScheduledJobRunRecorder.LAST_SUCCESS_METER).tag("job", "DailyJob").gauges()).hasSize(1);
        });
    }

    @Test
    void theItemCounterSeparatesSuccessAndFailure() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ScheduledJobItemCounter counter = new ScheduledJobItemCounter(registry);

        counter.success("DailyJob");
        counter.success("DailyJob");
        counter.failure("DailyJob");

        assertThat(registry.get(ScheduledJobItemCounter.METER_NAME).tag("job", "DailyJob").tag("result", "success").counter().count()).isEqualTo(2.0);
        assertThat(registry.get(ScheduledJobItemCounter.METER_NAME).tag("job", "DailyJob").tag("result", "failure").counter().count()).isEqualTo(1.0);
    }

    @Configuration
    static class Beans {

        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

        @Bean
        Clock clock() {
            return Clock.fixed(START, ZoneOffset.UTC);
        }

        @Bean
        ScheduledJobRunRecorder scheduledJobRunRecorder(MeterRegistry meterRegistry, Clock clock) {
            return new ScheduledJobRunRecorder(meterRegistry, clock);
        }

        @Bean
        ScheduledJobMetricsInitializer scheduledJobMetricsInitializer(org.springframework.beans.factory.config.ConfigurableListableBeanFactory beanFactory,
                                                                      org.springframework.core.env.Environment environment,
                                                                      ScheduledJobRunRecorder recorder, Clock clock) {
            return new ScheduledJobMetricsInitializer(beanFactory, environment, recorder, clock);
        }

        @Bean
        DailyJob dailyJob() {
            return new DailyJob();
        }

        @Bean
        FrequentJob frequentJob() {
            return new FrequentJob();
        }

        @Bean
        UnlockedSweep unlockedSweep() {
            return new UnlockedSweep();
        }
    }

    static class DailyJob {

        @Scheduled(cron = "0 0 3 * * *", zone = "${app.timezone}")
        @SchedulerLock(name = "daily", lockAtMostFor = "PT1M")
        public void run() {
        }
    }

    static class FrequentJob {

        @Scheduled(fixedDelayString = "PT5M")
        @SchedulerLock(name = "frequent", lockAtMostFor = "PT1M")
        public void run() {
        }
    }

    static class UnlockedSweep {

        @Scheduled(fixedDelay = 1000)
        public void run() {
        }
    }
}
