package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignMetrics;
import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotFoundException;
import com.red_escuela.backend.crm.campaign.repository.CampaignRepository;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class CampaignReader {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("validFrom"), Sort.Order.desc("id"));

    private final CampaignRepository campaignRepository;
    private final CampaignMetricsReader metricsReader;

    public CampaignReader(CampaignRepository campaignRepository, CampaignMetricsReader metricsReader) {
        this.campaignRepository = campaignRepository;
        this.metricsReader = metricsReader;
    }

    public CampaignResponse get(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId).orElseThrow(() -> new CampaignNotFoundException(campaignId));
        return CampaignResponse.of(campaign, metricsReader.of(campaignId));
    }

    public PageResponse<CampaignResponse> list(Collection<CampaignStatus> statuses, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize, NEWEST_FIRST);
        Page<Campaign> found = statuses.isEmpty() ? campaignRepository.findAll(pageable)
                : campaignRepository.findByStatusIn(statuses, pageable);
        List<Long> campaignIds = found.getContent().stream().map(Campaign::getId).toList();
        Map<Long, CampaignMetrics> metrics = metricsReader.ofAll(campaignIds);
        List<CampaignResponse> items = found.getContent().stream()
                .map(campaign -> CampaignResponse.of(campaign, metrics.getOrDefault(campaign.getId(), CampaignMetrics.none()))).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.getTotalElements());
    }
}
