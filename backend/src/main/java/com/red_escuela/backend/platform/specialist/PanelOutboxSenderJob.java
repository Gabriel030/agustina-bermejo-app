package com.red_escuela.backend.platform.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelOutboxSenderJob {

    private final PanelOutboxSender sender;

    public PanelOutboxSenderJob(PanelOutboxSender sender) {
        this.sender = sender;
    }

    @Scheduled(fixedDelayString = "${app.platform.panel-client.tick:PT30S}", initialDelayString = "${app.platform.panel-client.initial-delay:PT30S}", zone = "${app.timezone}")
    @SchedulerLock(name = "PanelOutboxSenderJob", lockAtMostFor = "PT2M", lockAtLeastFor = "PT5S")
    public void run() {
        sender.sendDueMessages();
    }
}
