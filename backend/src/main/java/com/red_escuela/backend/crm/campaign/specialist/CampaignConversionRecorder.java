package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.entity.CampaignConversion;
import com.red_escuela.backend.crm.campaign.repository.CampaignConversionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class CampaignConversionRecorder {

    private final CampaignConversionRepository conversionRepository;

    public CampaignConversionRecorder(CampaignConversionRepository conversionRepository) {
        this.conversionRepository = conversionRepository;
    }

    @Transactional
    public boolean record(Long campaignId, Long prospectId, Long programEnrollmentId, LocalDateTime now) {
        if (conversionRepository.existsByProspectIdAndCampaignId(prospectId, campaignId)) {
            return false;
        }
        conversionRepository.saveAndFlush(CampaignConversion.of(prospectId, campaignId, programEnrollmentId, now));
        return true;
    }
}
