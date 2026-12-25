package com.red_escuela.backend.crm.campaign.specialist;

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

@Component
@Transactional(readOnly = true)
public class CampaignReader {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("validFrom"), Sort.Order.desc("id"));

    private final CampaignRepository campaignRepository;

    public CampaignReader(CampaignRepository campaignRepository) {
        this.campaignRepository = campaignRepository;
    }

    public CampaignResponse get(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId).orElseThrow(() -> new CampaignNotFoundException(campaignId));
        return CampaignResponse.of(campaign);
    }

    public PageResponse<CampaignResponse> list(Collection<CampaignStatus> statuses, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize, NEWEST_FIRST);
        Page<Campaign> found = statuses.isEmpty() ? campaignRepository.findAll(pageable)
                : campaignRepository.findByStatusIn(statuses, pageable);
        List<CampaignResponse> items = found.getContent().stream().map(CampaignResponse::of).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.getTotalElements());
    }
}
