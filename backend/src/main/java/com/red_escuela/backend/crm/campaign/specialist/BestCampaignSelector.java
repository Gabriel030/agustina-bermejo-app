package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.dto.ApplicableCampaignResponse;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class BestCampaignSelector {

    private final CampaignCostEstimator costEstimator;

    public BestCampaignSelector(CampaignCostEstimator costEstimator) {
        this.costEstimator = costEstimator;
    }

    public Optional<ApplicableCampaignResponse> select(List<Campaign> candidates, LocalDate today) {
        Optional<ApplicableCampaignResponse> best = Optional.empty();
        for (Campaign candidate : candidates) {
            ApplicableCampaignResponse option = ApplicableCampaignResponse.of(candidate, costEstimator.estimateForYearOf(candidate, today));
            if (best.isEmpty() || isBetter(option, best.get())) {
                best = Optional.of(option);
            }
        }
        return best;
    }

    private boolean isBetter(ApplicableCampaignResponse option, ApplicableCampaignResponse currentBest) {
        Money benefit = option.estimatedAnnualBenefit();
        if (benefit == null) {
            return false;
        }
        return currentBest.estimatedAnnualBenefit() == null || benefit.isGreaterThan(currentBest.estimatedAnnualBenefit());
    }
}
