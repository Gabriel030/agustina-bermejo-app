package com.red_escuela.backend.platform.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelSyncJob {

    private final PanelSynchronizer synchronizer;

    public PanelSyncJob(PanelSynchronizer synchronizer) {
        this.synchronizer = synchronizer;
    }

    @Scheduled(fixedDelayString = "${app.platform.panel-client.tick:PT30S}", initialDelayString = "${app.platform.panel-client.initial-delay:PT30S}", zone = "${app.timezone}")
    @SchedulerLock(name = "PanelSyncJob", lockAtMostFor = "PT2M", lockAtLeastFor = "PT5S")
    public void run() {
        synchronizer.synchronizeIfDue();
    }
}
