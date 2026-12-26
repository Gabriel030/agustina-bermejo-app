package com.red_escuela.backend.crm.campaign.domain;

import com.red_escuela.backend.crm.campaign.exception.CampaignDefinitionTypeNotAllowedException;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;

public enum CampaignKind {
    COHORT_PROMOTION,
    COHORT_ENTRY;

    public static CampaignKind of(DiscountDefinitionKind definitionKind) {
        return switch (definitionKind) {
            case COHORT_PROMOTION -> COHORT_PROMOTION;
            case COHORT_ENTRY -> COHORT_ENTRY;
            case SCHOLARSHIP, ANNUAL_UPFRONT, PAYMENT_METHOD, INDIVIDUAL, EARLY_PAYMENT ->
                    throw new CampaignDefinitionTypeNotAllowedException();
        };
    }
}
