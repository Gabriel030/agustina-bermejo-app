package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.offer.domain.InstallmentsInYear;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class CampaignCostEstimator {

    private static final int ACADEMIC_YEAR_INSTALLMENTS = 12;

    private final DiscountCatalogPort catalogPort;

    public CampaignCostEstimator(DiscountCatalogPort catalogPort) {
        this.catalogPort = catalogPort;
    }

    public Optional<Money> estimateForYearOf(Campaign campaign, LocalDate today) {
        int installmentsInYear = InstallmentsInYear.of(ACADEMIC_YEAR_INSTALLMENTS, today);
        OfferingReference offering = OfferingReference.ofProgram(campaign.getProgramId());
        DiscountCostQuery query = new DiscountCostQuery(campaign.getDiscountDefinitionId(), offering, Optional.empty(), installmentsInYear);
        DiscountCostEstimate estimate = catalogPort.estimateCost(query);
        return estimate.cost().filter(cost -> !cost.isZero());
    }
}
