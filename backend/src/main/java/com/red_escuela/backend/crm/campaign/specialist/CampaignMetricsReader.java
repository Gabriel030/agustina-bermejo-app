package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignMetrics;
import com.red_escuela.backend.crm.campaign.repository.CampaignConversionRepository;
import com.red_escuela.backend.crm.campaign.repository.CampaignTotal;
import com.red_escuela.backend.crm.campaign.repository.ProspectCampaignAttributionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class CampaignMetricsReader {

    private final ProspectCampaignAttributionRepository attributionRepository;
    private final CampaignConversionRepository conversionRepository;

    public CampaignMetricsReader(ProspectCampaignAttributionRepository attributionRepository, CampaignConversionRepository conversionRepository) {
        this.attributionRepository = attributionRepository;
        this.conversionRepository = conversionRepository;
    }

    public CampaignMetrics of(Long campaignId) {
        long reached = attributionRepository.countByCampaignId(campaignId);
        long enrolled = conversionRepository.countByCampaignId(campaignId);
        return new CampaignMetrics(reached, enrolled);
    }

    public Map<Long, CampaignMetrics> ofAll(Collection<Long> campaignIds) {
        if (campaignIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> reached = totalsOf(attributionRepository.countByCampaignIds(campaignIds));
        Map<Long, Long> enrolled = totalsOf(conversionRepository.countByCampaignIds(campaignIds));
        Map<Long, CampaignMetrics> metrics = new HashMap<>();
        for (Long campaignId : campaignIds) {
            metrics.put(campaignId, new CampaignMetrics(reached.getOrDefault(campaignId, 0L), enrolled.getOrDefault(campaignId, 0L)));
        }
        return metrics;
    }

    private static Map<Long, Long> totalsOf(List<CampaignTotal> totals) {
        return totals.stream().collect(Collectors.toMap(CampaignTotal::getCampaignId, CampaignTotal::getTotal, Long::sum, HashMap::new));
    }
}
