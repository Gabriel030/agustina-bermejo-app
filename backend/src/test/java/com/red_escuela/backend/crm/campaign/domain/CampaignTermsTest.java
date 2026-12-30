package com.red_escuela.backend.crm.campaign.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.crm.campaign.exception.CampaignPeriodInvalidException;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CampaignTermsTest {

    private static CampaignTerms terms(LocalDate from, LocalDate to) {
        return new CampaignTerms("Campaña de otoño", 1L, 2L, null, from, to, Set.of(CampaignChannel.PROSPECT_CARD));
    }

    @Test
    void givenValidToBeforeValidFrom_whenBuildingTerms_thenPeriodIsRejected() {
        assertThatThrownBy(() -> terms(LocalDate.of(2030, 3, 2), LocalDate.of(2030, 3, 1)))
                .isInstanceOf(CampaignPeriodInvalidException.class);
    }

    @Test
    void givenSingleDayPeriod_whenBuildingTerms_thenItIsAccepted() {
        CampaignTerms terms = terms(LocalDate.of(2030, 3, 1), LocalDate.of(2030, 3, 1));

        assertThat(terms.validFrom()).isEqualTo(terms.validTo());
    }

    @Test
    void givenNoChannels_whenBuildingTerms_thenTermsHaveNoChannels() {
        CampaignTerms terms = new CampaignTerms("Campaña", 1L, 2L, null, LocalDate.of(2030, 3, 1), LocalDate.of(2030, 3, 2), Set.of());

        assertThat(terms.channels()).isEmpty();
    }
}
