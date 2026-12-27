package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstanceHealthSnapshot;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InstanceHealthSilenceJob {

    private final InstanceHealthKeeper healthKeeper;
    private final InstanceHealthMetrics healthMetrics;

    public InstanceHealthSilenceJob(InstanceHealthKeeper healthKeeper, InstanceHealthMetrics healthMetrics) {
        this.healthKeeper = healthKeeper;
        this.healthMetrics = healthMetrics;
    }

    @Scheduled(cron = "0 * * * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "InstanceHealthSilenceJob", lockAtMostFor = "PT55S", lockAtLeastFor = "PT5S")
    public void run() {
        List<InstanceHealthSnapshot> snapshots = healthKeeper.reassessAll();
        healthMetrics.publish(snapshots);
    }
}
