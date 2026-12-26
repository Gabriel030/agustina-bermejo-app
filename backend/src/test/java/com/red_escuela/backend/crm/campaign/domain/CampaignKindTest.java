package com.red_escuela.backend.crm.campaign.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.crm.campaign.exception.CampaignDefinitionTypeNotAllowedException;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CampaignKindTest {

    @Test
    void givenCohortPromotionDefinition_whenResolvingKind_thenKindIsCohortPromotion() {
        assertThat(CampaignKind.of(DiscountDefinitionKind.COHORT_PROMOTION)).isEqualTo(CampaignKind.COHORT_PROMOTION);
    }

    @Test
    void givenCohortEntryDefinition_whenResolvingKind_thenKindIsCohortEntry() {
        assertThat(CampaignKind.of(DiscountDefinitionKind.COHORT_ENTRY)).isEqualTo(CampaignKind.COHORT_ENTRY);
    }

    @ParameterizedTest
    @EnumSource(value = DiscountDefinitionKind.class, names = {"SCHOLARSHIP", "ANNUAL_UPFRONT", "PAYMENT_METHOD", "INDIVIDUAL", "EARLY_PAYMENT"})
    void givenOtherDefinitionType_whenResolvingKind_thenTypeIsNotAllowed(DiscountDefinitionKind definitionKind) {
        assertThatThrownBy(() -> CampaignKind.of(definitionKind)).isInstanceOf(CampaignDefinitionTypeNotAllowedException.class);
    }
}
