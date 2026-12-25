package com.red_escuela.backend.crm.campaign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.crm.campaign.usecase.EndDueCampaignsUseCase;
import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.JdbcCurriculumPlans;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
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
class CampaignControllerIT extends AbstractOverdueContactIT {

    private static final long PROMOTION = 8101L;
    private static final long ENTRY = 8102L;
    private static final long SCHOLARSHIP = 8103L;
    private static final long ANNUAL_UPFRONT = 8104L;
    private static final long PAYMENT_METHOD = 8105L;
    private static final long ARCHIVED = 8106L;
    private static final long MISSING = 8199L;
    private static final LocalDate WINDOW_FROM = LocalDate.of(2030, 3, 1);
    private static final LocalDate WINDOW_TO = LocalDate.of(2030, 6, 30);

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DiscountCatalogPort catalogPort;
    @Autowired private EndDueCampaignsUseCase endDueCampaigns;

    private String director;
    private String administrative;
    private String teacher;
    private long programId;
    private long cohortId;

    @BeforeEach
    void seed() {
        cleanCampaigns();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 2, 10), LocalTime.of(10, 0)));
        director = token("DIRECTOR");
        administrative = token("ADMINISTRATIVO");
        teacher = token("DOCENTE");
        programId = jdbc.queryForObject("insert into program (name, total_years, total_credits_required, currency, status) values ('Carrera campañas', 3, 0, 'ARS', 'ACTIVE') returning id", Long.class);
        cohortId = JdbcCurriculumPlans.openCohortIdOf(jdbc, programId);
        stub(PROMOTION, DiscountDefinitionKind.COHORT_PROMOTION, false, Optional.of(WINDOW_FROM), Optional.of(WINDOW_TO));
        stub(ENTRY, DiscountDefinitionKind.COHORT_ENTRY, false, Optional.empty(), Optional.empty());
        stub(SCHOLARSHIP, DiscountDefinitionKind.SCHOLARSHIP, false, Optional.empty(), Optional.empty());
        stub(ANNUAL_UPFRONT, DiscountDefinitionKind.ANNUAL_UPFRONT, false, Optional.empty(), Optional.empty());
        stub(PAYMENT_METHOD, DiscountDefinitionKind.PAYMENT_METHOD, false, Optional.empty(), Optional.empty());
        stub(ARCHIVED, DiscountDefinitionKind.COHORT_PROMOTION, true, Optional.empty(), Optional.empty());
        doReturn(Optional.empty()).when(catalogPort).findDefinition(MISSING);
    }

    @AfterEach
    void cleanCampaigns() {
        jdbc.update("delete from campaign");
        jdbc.update("delete from program_cohort where program_id in (select id from program where name = 'Carrera campañas')");
        jdbc.update("delete from curriculum_plan where program_id in (select id from program where name = 'Carrera campañas')");
        jdbc.update("delete from program where name = 'Carrera campañas'");
    }

    private void stub(long id, DiscountDefinitionKind kind, boolean archived, Optional<LocalDate> from, Optional<LocalDate> to) {
        doReturn(Optional.of(new DiscountDefinitionSummary(id, "Definición " + id, kind, archived, from, to))).when(catalogPort).findDefinition(id);
    }

    private String token(String role) {
        Person person = newPerson(role.toLowerCase(), role);
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private String body(long definitionId, String from, String to, Long cohort, Long version) {
        String cohortPart = cohort == null ? "" : ",\"programCohortId\":" + cohort;
        String versionPart = version == null ? "" : ",\"version\":" + version;
        return "{\"name\":\"Campaña de otoño\",\"discountDefinitionId\":" + definitionId + ",\"programId\":" + programId + cohortPart
                + ",\"validFrom\":\"" + from + "\",\"validTo\":\"" + to + "\",\"channels\":[\"PROSPECT_CARD\",\"COMMUNICATION\"]" + versionPart + "}";
    }

    private String insideWindowBody(long definitionId) {
        return body(definitionId, "2030-03-10", "2030-05-31", null, null);
    }

    private long createCampaign(long definitionId, String from, String to) throws Exception {
        String response = send(post("/campaigns"), director, body(definitionId, from, to, null, null))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private long createValidCampaign() throws Exception {
        return createCampaign(PROMOTION, "2030-03-10", "2030-05-31");
    }

    private long auditCount(String action, long campaignId) {
        return jdbc.queryForObject("select count(*) from audit_log where action = ? and entity_type = 'CAMPAIGN' and entity_id = ?", Long.class, action, campaignId);
    }

    private String statusOf(long campaignId) {
        return jdbc.queryForObject("select status from campaign where id = ?", String.class, campaignId);
    }

    @Test
    void givenCohortPromotionDefinition_whenDirectorCreates_thenCampaignIsDraftWithKindAndNoPercentage() throws Exception {
        String response = send(post("/campaigns"), director, body(PROMOTION, "2030-03-10", "2030-05-31", cohortId, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.kind").value("COHORT_PROMOTION"))
                .andExpect(jsonPath("$.discountDefinitionId").value(PROMOTION))
                .andExpect(jsonPath("$.programCohortId").value(cohortId))
                .andExpect(jsonPath("$.channels[0]").value("PROSPECT_CARD"))
                .andExpect(jsonPath("$.channels[1]").value("COMMUNICATION"))
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(response).has("percentage")).isFalse();
        assertThat(auditCount("CAMPAIGN_CREATED", objectMapper.readTree(response).get("id").asLong())).isEqualTo(1);
    }

    @Test
    void givenCohortEntryDefinition_whenDirectorCreates_thenKindIsCohortEntry() throws Exception {
        send(post("/campaigns"), director, insideWindowBody(ENTRY)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("COHORT_ENTRY"));
    }

    @Test
    void givenDefinitionOfAnotherType_whenCreating_thenTypeIsNotAllowed() throws Exception {
        for (long definitionId : new long[] {SCHOLARSHIP, ANNUAL_UPFRONT, PAYMENT_METHOD}) {
            send(post("/campaigns"), director, insideWindowBody(definitionId)).andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("CAMPAIGN_DEFINITION_TYPE_NOT_ALLOWED"));
        }
    }

    @Test
    void givenMissingOrArchivedDefinition_whenCreating_thenDefinitionIsUnavailable() throws Exception {
        for (long definitionId : new long[] {MISSING, ARCHIVED}) {
            send(post("/campaigns"), director, insideWindowBody(definitionId)).andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("CAMPAIGN_DEFINITION_UNAVAILABLE"));
        }
    }

    @Test
    void givenValidToBeforeValidFrom_whenCreating_thenPeriodIsInvalid() throws Exception {
        send(post("/campaigns"), director, body(PROMOTION, "2030-05-31", "2030-03-10", null, null)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_PERIOD_INVALID"));
    }

    @Test
    void givenUnknownProgram_whenCreating_thenScopeIsInvalid() throws Exception {
        programId = 987654321L;

        send(post("/campaigns"), director, insideWindowBody(PROMOTION)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_SCOPE_INVALID"));
    }

    @Test
    void givenBlankName_whenCreating_thenRequestIsRejected() throws Exception {
        send(post("/campaigns"), director, insideWindowBody(PROMOTION).replace("Campaña de otoño", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void givenValidDraft_whenDirectorActivates_thenItIsActiveAndAudited() throws Exception {
        long campaignId = createValidCampaign();

        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(statusOf(campaignId)).isEqualTo("ACTIVE");
        assertThat(auditCount("CAMPAIGN_ACTIVATED", campaignId)).isEqualTo(1);
    }

    @Test
    void givenActiveCampaign_whenActivatingAgain_thenNothingChanges() throws Exception {
        long campaignId = createValidCampaign();
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());
        long versionAfterFirst = jdbc.queryForObject("select version from campaign where id = ?", Long.class, campaignId);

        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(jdbc.queryForObject("select version from campaign where id = ?", Long.class, campaignId)).isEqualTo(versionAfterFirst);
        assertThat(auditCount("CAMPAIGN_ACTIVATED", campaignId)).isEqualTo(1);
    }

    @Test
    void givenPeriodBeyondDefinitionWindow_whenActivating_thenItIsRejectedAndStaysDraft() throws Exception {
        long campaignId = createCampaign(PROMOTION, "2030-03-10", "2030-07-01");

        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_OUTSIDE_DEFINITION_WINDOW"));

        assertThat(statusOf(campaignId)).isEqualTo("DRAFT");
        assertThat(auditCount("CAMPAIGN_ACTIVATED", campaignId)).isZero();
    }

    @Test
    void givenPeriodStartingBeforeDefinitionWindow_whenActivating_thenItIsRejected() throws Exception {
        long campaignId = createCampaign(PROMOTION, "2030-02-28", "2030-05-31");

        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_OUTSIDE_DEFINITION_WINDOW"));
    }

    @Test
    void givenDefinitionArchivedAfterCreation_whenActivating_thenDefinitionIsUnavailable() throws Exception {
        long campaignId = createValidCampaign();
        stub(PROMOTION, DiscountDefinitionKind.COHORT_PROMOTION, true, Optional.of(WINDOW_FROM), Optional.of(WINDOW_TO));

        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_DEFINITION_UNAVAILABLE"));
    }

    @Test
    void givenActiveCampaignPastValidTo_whenDailyJobRuns_thenItEnds() throws Exception {
        long campaignId = createCampaign(PROMOTION, "2030-03-10", "2030-03-20");
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 3, 20), LocalTime.of(10, 0)));
        assertThat(endDueCampaigns.endDueCampaigns()).isZero();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 3, 21), LocalTime.of(10, 0)));

        int ended = endDueCampaigns.endDueCampaigns();

        assertThat(ended).isEqualTo(1);
        assertThat(statusOf(campaignId)).isEqualTo("ENDED");
        assertThat(auditCount("CAMPAIGN_ENDED", campaignId)).isEqualTo(1);
    }

    @Test
    void givenDraftPastValidTo_whenDailyJobRuns_thenItStaysDraft() throws Exception {
        long campaignId = createCampaign(PROMOTION, "2030-03-10", "2030-03-20");
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 4, 1), LocalTime.of(10, 0)));

        assertThat(endDueCampaigns.endDueCampaigns()).isZero();

        assertThat(statusOf(campaignId)).isEqualTo("DRAFT");
    }

    @Test
    void givenActiveCampaign_whenDirectorEndsIt_thenItEndsAndIsAudited() throws Exception {
        long campaignId = createValidCampaign();
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());

        send(post("/campaigns/" + campaignId + "/end"), director, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENDED"));

        assertThat(auditCount("CAMPAIGN_ENDED", campaignId)).isEqualTo(1);
    }

    @Test
    void givenDraft_whenEnding_thenItIsAConflict() throws Exception {
        long campaignId = createValidCampaign();

        send(post("/campaigns/" + campaignId + "/end"), director, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_NOT_ACTIVE"));
    }

    @Test
    void givenEndedCampaign_whenActivating_thenItIsAConflict() throws Exception {
        long campaignId = createValidCampaign();
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());
        send(post("/campaigns/" + campaignId + "/end"), director, null).andExpect(status().isOk());

        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_ENDED"));
    }

    @Test
    void givenDraft_whenEditing_thenTermsChangeAndEditIsAudited() throws Exception {
        long campaignId = createValidCampaign();

        send(put("/campaigns/" + campaignId), director, body(ENTRY, "2030-04-01", "2030-04-30", null, 0L)).andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("COHORT_ENTRY"))
                .andExpect(jsonPath("$.validFrom").value("2030-04-01"));

        assertThat(auditCount("CAMPAIGN_UPDATED", campaignId)).isEqualTo(1);
    }

    @Test
    void givenActiveCampaign_whenEditing_thenItIsAConflict() throws Exception {
        long campaignId = createValidCampaign();
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());
        long version = jdbc.queryForObject("select version from campaign where id = ?", Long.class, campaignId);

        send(put("/campaigns/" + campaignId), director, body(PROMOTION, "2030-04-01", "2030-04-30", null, version)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_NOT_DRAFT"));
    }

    @Test
    void givenStaleVersion_whenEditing_thenItIsAConflict() throws Exception {
        long campaignId = createValidCampaign();

        send(put("/campaigns/" + campaignId), director, body(PROMOTION, "2030-04-01", "2030-04-30", null, 41L)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_STALE"));
    }

    @Test
    void givenCampaignsInSeveralStatuses_whenAdministrativeLists_thenFilterAndDetailWork() throws Exception {
        long draftId = createValidCampaign();
        long activeId = createValidCampaign();
        send(post("/campaigns/" + activeId + "/activate"), director, null).andExpect(status().isOk());

        send(get("/campaigns"), administrative, null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
        send(get("/campaigns?statuses=ACTIVE"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.items[0].id").value(activeId));
        send(get("/campaigns/" + draftId), administrative, null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void givenUnknownCampaign_whenGettingIt_thenItIsNotFound() throws Exception {
        send(get("/campaigns/987654"), director, null).andExpect(status().isNotFound());
    }

    @Test
    void givenUserWithoutManagePermission_whenCreatingOrActivating_thenForbidden() throws Exception {
        long campaignId = createValidCampaign();

        send(post("/campaigns"), administrative, insideWindowBody(PROMOTION)).andExpect(status().isForbidden());
        send(post("/campaigns/" + campaignId + "/activate"), administrative, null).andExpect(status().isForbidden());
        send(post("/campaigns/" + campaignId + "/end"), administrative, null).andExpect(status().isForbidden());
        send(put("/campaigns/" + campaignId), administrative, body(PROMOTION, "2030-04-01", "2030-04-30", null, 0L)).andExpect(status().isForbidden());
        assertThat(statusOf(campaignId)).isEqualTo("DRAFT");
    }

    @Test
    void givenUserWithoutReadPermission_whenReading_thenForbidden() throws Exception {
        long campaignId = createValidCampaign();

        send(get("/campaigns"), teacher, null).andExpect(status().isForbidden());
        send(get("/campaigns/" + campaignId), teacher, null).andExpect(status().isForbidden());
    }
}
