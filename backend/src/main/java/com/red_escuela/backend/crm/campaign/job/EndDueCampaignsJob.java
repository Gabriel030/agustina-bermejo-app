package com.red_escuela.backend.crm.campaign.job;

import com.red_escuela.backend.crm.campaign.usecase.EndDueCampaignsUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EndDueCampaignsJob {

    private final EndDueCampaignsUseCase endDueCampaignsUseCase;

    public EndDueCampaignsJob(EndDueCampaignsUseCase endDueCampaignsUseCase) {
        this.endDueCampaignsUseCase = endDueCampaignsUseCase;
    }

    @RequiresModule(RequiresModule.CRM)
    @Scheduled(cron = "0 50 4 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "EndDueCampaignsJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        endDueCampaignsUseCase.endDueCampaigns();
    }
}
