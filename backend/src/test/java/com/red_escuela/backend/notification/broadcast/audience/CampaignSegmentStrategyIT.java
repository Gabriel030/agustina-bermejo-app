package com.red_escuela.backend.notification.broadcast.audience;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.notification.broadcast.audience.domain.SegmentKey;
import com.red_escuela.backend.notification.broadcast.audience.domain.SegmentQuantifier;
import com.red_escuela.backend.notification.broadcast.audience.dto.SegmentCriterionRequest;
import com.red_escuela.backend.notification.broadcast.audience.dto.SegmentSpecRequest;
import com.red_escuela.backend.notification.broadcast.audience.exception.InvalidSegmentCriterionException;
import com.red_escuela.backend.notification.broadcast.audience.specialist.SegmentResolver;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import com.red_escuela.backend.shared.time.MutableClock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class CampaignSegmentStrategyIT extends AbstractOverdueContactIT {

    private static final long PROMOTION = 8401L;
    private static final String PROGRAM_NAME = "Carrera de segmento";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DiscountCatalogPort catalogPort;
    @Autowired private SegmentResolver segmentResolver;
    @Autowired private FeatureSnapshotHolder snapshotHolder;

    private String director;
    private long programId;

    @BeforeEach
    void seed() {
        cleanCampaigns();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 4, 10), LocalTime.of(10, 0)));
        director = "Bearer " + jwtService.generateAccessToken(newPerson("director", "DIRECTOR"));
        programId = jdbc.queryForObject("insert into program (name, total_years, total_credits_required, currency, status) values (?, 3, 0, 'ARS', 'ACTIVE') returning id", Long.class, PROGRAM_NAME);
        DiscountDefinitionSummary summary = new DiscountDefinitionSummary(PROMOTION, "Definición", DiscountDefinitionKind.COHORT_PROMOTION, false,
                Optional.empty(), Optional.empty());
        doReturn(Optional.of(summary)).when(catalogPort).findDefinition(PROMOTION);
    }

    @AfterEach
    void cleanCampaigns() {
        jdbc.update("delete from campaign_enrollment_reservation");
        jdbc.update("delete from campaign_conversion");
        jdbc.update("delete from prospect_campaign_attribution");
        jdbc.update("delete from campaign");
        jdbc.update("delete from program where name = ?", PROGRAM_NAME);
        jdbc.update("update platform_feature set enabled = true, version = 0 where code = 'CRM'");
        snapshotHolder.refresh();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        request.header("Authorization", director);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private long activeCampaign() throws Exception {
        String body = "{\"name\":\"Campaña de segmento\",\"discountDefinitionId\":" + PROMOTION + ",\"programId\":" + programId
                + ",\"validFrom\":\"2030-03-01\",\"validTo\":\"2030-06-30\",\"channels\":[\"PROSPECT_CARD\",\"COMMUNICATION\"]}";
        String response = send(post("/campaigns"), body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long campaignId = objectMapper.readTree(response).get("id").asLong();
        send(post("/campaigns/" + campaignId + "/activate"), null).andExpect(status().isOk());
        return campaignId;
    }

    private Student attributed(long campaignId, String channel) throws Exception {
        Student prospect = newStudent();
        send(post("/campaigns/" + campaignId + "/attributions"), "{\"prospectId\":" + prospect.getId() + ",\"channel\":\"" + channel + "\"}")
                .andExpect(status().isOk());
        return prospect;
    }

    private Set<Long> resolve(long campaignId) {
        SegmentSpecRequest spec = new SegmentSpecRequest(1, SegmentQuantifier.ALL,
                List.of(new SegmentCriterionRequest(SegmentKey.CAMPAIGN, String.valueOf(campaignId))));
        return segmentResolver.resolvePersonIds(spec);
    }

    @Test
    void givenProspectsAttributedByDifferentChannels_whenResolvingCampaign_thenOnlyCommunicationAttributionsAreIncluded() throws Exception {
        long campaignId = activeCampaign();
        Student reached = attributed(campaignId, "COMMUNICATION");
        attributed(campaignId, "PROSPECT_CARD");

        assertThat(resolve(campaignId)).containsExactly(reached.getPerson().getId());
    }

    @Test
    void givenEndedCampaign_whenResolvingCampaign_thenNobodyIsReturned() throws Exception {
        long campaignId = activeCampaign();
        attributed(campaignId, "COMMUNICATION");
        send(post("/campaigns/" + campaignId + "/end"), null).andExpect(status().isOk());

        assertThat(resolve(campaignId)).isEmpty();
    }

    @Test
    void givenProspectWithInactivePerson_whenResolvingCampaign_thenItIsExcluded() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributed(campaignId, "COMMUNICATION");
        jdbc.update("update person set status = ? where id = ?", StatusType.DELETED.name(), prospect.getPerson().getId());

        assertThat(resolve(campaignId)).isEmpty();
    }

    @Test
    void givenNonNumericCampaignId_whenResolvingCampaign_thenCriterionIsRejected() {
        SegmentSpecRequest spec = new SegmentSpecRequest(1, SegmentQuantifier.ALL, List.of(new SegmentCriterionRequest(SegmentKey.CAMPAIGN, "abc")));

        assertThatThrownBy(() -> segmentResolver.resolvePersonIds(spec)).isInstanceOf(InvalidSegmentCriterionException.class);
    }

    @Test
    void givenCrmSwitchedOff_whenListingSegments_thenCampaignIsHidden() {
        assertThat(segmentResolver.availableSegments()).extracting(descriptor -> descriptor.key()).contains(SegmentKey.CAMPAIGN);

        jdbc.update("update platform_feature set enabled = false where code = 'CRM'");
        snapshotHolder.refresh();

        assertThat(segmentResolver.availableSegments()).extracting(descriptor -> descriptor.key()).doesNotContain(SegmentKey.CAMPAIGN);
    }
}
