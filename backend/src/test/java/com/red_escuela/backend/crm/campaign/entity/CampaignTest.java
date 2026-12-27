package com.red_escuela.backend.crm.campaign.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.domain.CampaignTerms;
import com.red_escuela.backend.crm.campaign.exception.CampaignEndedException;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotActiveException;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotDraftException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CampaignTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 3, 1, 10, 0);
    private static final LocalDate VALID_TO = LocalDate.of(2030, 3, 31);

    private static CampaignTerms terms(String name) {
        return new CampaignTerms(name, 1L, 2L, 3L, LocalDate.of(2030, 3, 1), VALID_TO, Set.of(CampaignChannel.PROSPECT_CARD));
    }

    private static Campaign draft() {
        return Campaign.draft(terms("Otoño"), CampaignKind.COHORT_PROMOTION, 9L, NOW);
    }

    private static Campaign active() {
        Campaign campaign = draft();
        campaign.activate(NOW);
        return campaign;
    }

    @Test
    void givenTerms_whenDrafting_thenCampaignIsDraftWithTheCopiedKind() {
        Campaign campaign = draft();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.DRAFT);
        assertThat(campaign.getKind()).isEqualTo(CampaignKind.COHORT_PROMOTION);
        assertThat(campaign.getChannels()).containsExactly(CampaignChannel.PROSPECT_CARD);
    }

    @Test
    void givenDraft_whenEditing_thenTermsChange() {
        Campaign campaign = draft();

        campaign.edit(terms("Invierno"), CampaignKind.COHORT_ENTRY, NOW.plusDays(1));

        assertThat(campaign.getName()).isEqualTo("Invierno");
        assertThat(campaign.getKind()).isEqualTo(CampaignKind.COHORT_ENTRY);
    }

    @Test
    void givenActive_whenEditing_thenItIsRejected() {
        Campaign campaign = active();

        assertThatThrownBy(() -> campaign.edit(terms("Invierno"), CampaignKind.COHORT_PROMOTION, NOW))
                .isInstanceOf(CampaignNotDraftException.class);
    }

    @Test
    void givenDraft_whenActivating_thenItBecomesActive() {
        Campaign campaign = draft();

        boolean changed = campaign.activate(NOW);

        assertThat(changed).isTrue();
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
    }

    @Test
    void givenActive_whenActivatingAgain_thenNothingChanges() {
        Campaign campaign = active();

        boolean changed = campaign.activate(NOW.plusDays(1));

        assertThat(changed).isFalse();
        assertThat(campaign.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void givenEnded_whenActivating_thenItIsRejected() {
        Campaign campaign = active();
        campaign.end(NOW);

        assertThatThrownBy(() -> campaign.activate(NOW)).isInstanceOf(CampaignEndedException.class);
    }

    @Test
    void givenActive_whenEnding_thenItBecomesEnded() {
        Campaign campaign = active();

        boolean changed = campaign.end(NOW);

        assertThat(changed).isTrue();
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ENDED);
    }

    @Test
    void givenEnded_whenEndingAgain_thenNothingChanges() {
        Campaign campaign = active();
        campaign.end(NOW);

        assertThat(campaign.end(NOW.plusDays(1))).isFalse();
    }

    @Test
    void givenDraft_whenEnding_thenItIsRejected() {
        Campaign campaign = draft();

        assertThatThrownBy(() -> campaign.end(NOW)).isInstanceOf(CampaignNotActiveException.class);
    }

    @Test
    void givenActiveCampaign_whenTodayIsAfterValidTo_thenItIsExpired() {
        assertThat(active().expiredOn(VALID_TO.plusDays(1))).isTrue();
    }

    @Test
    void givenActiveCampaign_whenTodayIsValidTo_thenItIsNotExpired() {
        assertThat(active().expiredOn(VALID_TO)).isFalse();
    }

    @Test
    void givenDraftPastValidTo_whenCheckingExpiry_thenItIsNotExpired() {
        assertThat(draft().expiredOn(VALID_TO.plusDays(10))).isFalse();
    }
}
