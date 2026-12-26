package com.red_escuela.backend.crm.campaign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.enrollment.events.ProgramApplicationApprovedEvent;
import com.red_escuela.backend.enrollment.events.ProgramEnrollmentWithdrawnEvent;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.JdbcCurriculumPlans;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class CampaignAttributionIT extends AbstractOverdueContactIT {

    private static final long PROMOTION = 8201L;
    private static final long OTHER_PROMOTION = 8202L;
    private static final String CAMPAIGN_PROGRAM_NAME = "Carrera atribuida";
    private static final String OTHER_PROGRAM_NAME = "Otra carrera atribuida";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DiscountCatalogPort catalogPort;
    @Autowired private ApplicationEventPublisher eventPublisher;

    private String director;
    private String administrative;
    private Person directorPerson;
    private long programId;
    private long otherProgramId;
    private long cohortId;
    private long campaignsBudgetId;
    private long scholarshipsBudgetId;
    private long individualOffersBudgetId;
    private long nextEnrollmentId;

    @BeforeEach
    void seed() throws Exception {
        cleanCampaigns();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 4, 10), LocalTime.of(10, 0)));
        directorPerson = newPerson("director", "DIRECTOR");
        director = "Bearer " + jwtService.generateAccessToken(directorPerson);
        administrative = "Bearer " + jwtService.generateAccessToken(newPerson("administrativo", "ADMINISTRATIVO"));
        programId = insertProgram(CAMPAIGN_PROGRAM_NAME);
        otherProgramId = insertProgram(OTHER_PROGRAM_NAME);
        cohortId = JdbcCurriculumPlans.openCohortIdOf(jdbc, programId);
        stubDefinition(PROMOTION);
        stubDefinition(OTHER_PROMOTION);
        stubCost("100.00");
        nextEnrollmentId = 700_000L;
        campaignsBudgetId = createBudget("CAMPAIGNS", "1000.00");
        scholarshipsBudgetId = createBudget("SCHOLARSHIPS", "1000.00");
        individualOffersBudgetId = createBudget("INDIVIDUAL_OFFERS", "1000.00");
    }

    @AfterEach
    void cleanCampaigns() {
        jdbc.update("delete from campaign_enrollment_reservation");
        jdbc.update("delete from campaign_conversion");
        jdbc.update("delete from prospect_campaign_attribution");
        jdbc.update("delete from campaign");
        jdbc.update("delete from discount_budget_entry");
        jdbc.update("delete from discount_budget");
        jdbc.update("delete from person_follow_up_task where description like 'No se pudo reservar el descuento de la campaña%'");
        jdbc.update("delete from program_enrollment where program_id in (select id from program where name in (?, ?))", CAMPAIGN_PROGRAM_NAME, OTHER_PROGRAM_NAME);
        jdbc.update("delete from program_cohort where program_id in (select id from program where name in (?, ?))", CAMPAIGN_PROGRAM_NAME, OTHER_PROGRAM_NAME);
        jdbc.update("delete from curriculum_plan where program_id in (select id from program where name in (?, ?))", CAMPAIGN_PROGRAM_NAME, OTHER_PROGRAM_NAME);
        jdbc.update("delete from program where name in (?, ?)", CAMPAIGN_PROGRAM_NAME, OTHER_PROGRAM_NAME);
    }

    private long insertProgram(String name) {
        return jdbc.queryForObject("insert into program (name, total_years, total_credits_required, currency, status) values (?, 3, 0, 'ARS', 'ACTIVE') returning id", Long.class, name);
    }

    private void stubDefinition(long id) {
        DiscountDefinitionSummary summary = new DiscountDefinitionSummary(id, "Definición " + id, DiscountDefinitionKind.COHORT_PROMOTION, false,
                Optional.empty(), Optional.empty());
        doReturn(Optional.of(summary)).when(catalogPort).findDefinition(id);
    }

    private void stubCost(String amount) {
        doReturn(DiscountCostEstimate.estimated(Money.of(new BigDecimal(amount), Currency.ARS))).when(catalogPort).estimateCost(any());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private long createBudget(String line, String limit) throws Exception {
        String response = send(post("/discount-budgets"), director, "{\"line\":\"" + line + "\",\"year\":2030,\"limit\":{\"amount\":\"" + limit
                + "\",\"currency\":\"ARS\"}}").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private long createCampaign(long definitionId, long forProgramId, Long forCohortId, String from, String to) throws Exception {
        String cohortPart = forCohortId == null ? "" : ",\"programCohortId\":" + forCohortId;
        String body = "{\"name\":\"Campaña de otoño\",\"discountDefinitionId\":" + definitionId + ",\"programId\":" + forProgramId + cohortPart
                + ",\"validFrom\":\"" + from + "\",\"validTo\":\"" + to + "\",\"channels\":[\"PROSPECT_CARD\",\"COMMUNICATION\"]}";
        String response = send(post("/campaigns"), director, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private long activeCampaign() throws Exception {
        return activeCampaign(PROMOTION, programId, null, "2030-03-01", "2030-06-30");
    }

    private long activeCampaign(long definitionId, long forProgramId, Long forCohortId, String from, String to) throws Exception {
        long campaignId = createCampaign(definitionId, forProgramId, forCohortId, from, to);
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());
        return campaignId;
    }

    private ResultActions attribute(long campaignId, Student prospect, String channel, String token) throws Exception {
        return send(post("/campaigns/" + campaignId + "/attributions"), token, "{\"prospectId\":" + prospect.getId() + ",\"channel\":\"" + channel + "\"}");
    }

    private Student attributedProspect(long campaignId) throws Exception {
        Student prospect = newStudent();
        attribute(campaignId, prospect, "PROSPECT_CARD", director).andExpect(status().isOk());
        return prospect;
    }

    private long approve(Student student, long approvedProgramId) {
        long enrollmentId = nextEnrollmentId++;
        publishApproval(student, approvedProgramId, enrollmentId);
        return enrollmentId;
    }

    private void publishApproval(Student student, long approvedProgramId, long enrollmentId) {
        eventPublisher.publishEvent(ProgramApplicationApprovedEvent.approvedFor(1L, student.getPerson().getId(), "Carrera", approvedProgramId, enrollmentId));
    }

    private ResultActions campaign(long campaignId) throws Exception {
        return send(get("/campaigns/" + campaignId), director, null).andExpect(status().isOk());
    }

    private long auditCount(String action, long campaignId) {
        return jdbc.queryForObject("select count(*) from audit_log where action = ? and entity_type = 'CAMPAIGN' and entity_id = ?", Long.class, action, campaignId);
    }

    private BigDecimal netReserved(long budgetId) {
        return ledgerTotal(budgetId, "RESERVATION").subtract(ledgerTotal(budgetId, "RELEASE"));
    }

    private BigDecimal ledgerTotal(long budgetId, String type) {
        return jdbc.queryForObject("select coalesce(sum(amount), 0) from discount_budget_entry where budget_id = ? and type = ?", BigDecimal.class, budgetId, type);
    }

    private long rejectionTasks(Student student) {
        return jdbc.queryForObject("select count(*) from person_follow_up_task where person_id = ? and description like 'No se pudo reservar el descuento de la campaña%'",
                Long.class, student.getPerson().getId());
    }

    @Test
    void givenActiveCampaign_whenDirectorAttributesProspect_thenAttributionIsStoredAuditedAndCounted() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = newStudent();

        attribute(campaignId, prospect, "ACADEMIC_OFFER", director).andExpect(status().isOk())
                .andExpect(jsonPath("$.campaignId").value(campaignId))
                .andExpect(jsonPath("$.prospectId").value(prospect.getId()))
                .andExpect(jsonPath("$.channel").value("ACADEMIC_OFFER"));

        assertThat(jdbc.queryForObject("select channel from prospect_campaign_attribution where campaign_id = ? and prospect_id = ?", String.class,
                campaignId, prospect.getId())).isEqualTo("ACADEMIC_OFFER");
        assertThat(auditCount("CAMPAIGN_PROSPECT_ATTRIBUTED", campaignId)).isEqualTo(1);
        campaign(campaignId).andExpect(jsonPath("$.reachedCount").value(1));
    }

    @Test
    void givenAttributedProspect_whenAttributedAgain_thenItIsIdempotentAndAuditedOnce() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);

        attribute(campaignId, prospect, "COMMUNICATION", director).andExpect(status().isOk()).andExpect(jsonPath("$.channel").value("PROSPECT_CARD"));

        assertThat(jdbc.queryForObject("select count(*) from prospect_campaign_attribution where campaign_id = ?", Long.class, campaignId)).isEqualTo(1);
        assertThat(auditCount("CAMPAIGN_PROSPECT_ATTRIBUTED", campaignId)).isEqualTo(1);
    }

    @Test
    void givenDraftCampaign_whenAttributing_thenItIsRejectedAsNotAttributable() throws Exception {
        long campaignId = createCampaign(PROMOTION, programId, null, "2030-03-01", "2030-06-30");

        attribute(campaignId, newStudent(), "PROSPECT_CARD", director).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAMPAIGN_NOT_ATTRIBUTABLE"));
    }

    @Test
    void givenUserWithoutManagePermission_whenAttributing_thenForbidden() throws Exception {
        long campaignId = activeCampaign();

        attribute(campaignId, newStudent(), "PROSPECT_CARD", administrative).andExpect(status().isForbidden());
    }

    @Test
    void givenTwoActiveCampaigns_whenSameProspectIsAttributedToBoth_thenBothHoldIt() throws Exception {
        long first = activeCampaign();
        long second = activeCampaign(OTHER_PROMOTION, programId, null, "2030-03-01", "2030-06-30");
        Student prospect = newStudent();

        attribute(first, prospect, "PROSPECT_CARD", director).andExpect(status().isOk());
        attribute(second, prospect, "COMMUNICATION", director).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("select count(*) from prospect_campaign_attribution where prospect_id = ?", Long.class, prospect.getId())).isEqualTo(2);
    }

    @Test
    void givenAttributedProspect_whenApprovedInCampaignProgramWithinValidity_thenCampaignCountsOneEnrolled() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);

        approve(prospect, programId);

        campaign(campaignId).andExpect(jsonPath("$.reachedCount").value(1)).andExpect(jsonPath("$.enrolledCount").value(1));
    }

    @Test
    void givenSameProspectApprovedTwice_whenCounting_thenItCountsOnce() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);

        approve(prospect, programId);
        approve(prospect, programId);

        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(1));
    }

    @Test
    void givenApprovalOutsideValidity_whenCounting_thenItDoesNotCount() throws Exception {
        long campaignId = activeCampaign(PROMOTION, programId, null, "2030-05-01", "2030-06-30");
        Student prospect = attributedProspect(campaignId);

        approve(prospect, programId);

        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(0));
        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("0.00");
    }

    @Test
    void givenApprovalInAnotherProgram_whenCounting_thenItDoesNotCount() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);

        approve(prospect, otherProgramId);

        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(0));
        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("0.00");
    }

    @Test
    void givenApprovedProspectNeverAttributed_whenCounting_thenItDoesNotCount() throws Exception {
        long campaignId = activeCampaign();

        approve(newStudent(), programId);

        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(0));
    }

    @Test
    void givenCampaignWithCohort_whenApprovedInThatCohort_thenCountsAndInAnotherCohortDoesNot() throws Exception {
        long campaignId = activeCampaign(PROMOTION, programId, cohortId, "2030-03-01", "2030-06-30");
        Student inCohort = attributedProspect(campaignId);
        Student outOfCohort = attributedProspect(campaignId);
        long inCohortEnrollment = JdbcCurriculumPlans.enrollmentOf(jdbc, inCohort.getId(), programId);
        jdbc.update("update program_enrollment set program_cohort_id = ? where id = ?", cohortId, inCohortEnrollment);
        long outOfCohortEnrollment = JdbcCurriculumPlans.enrollmentOf(jdbc, outOfCohort.getId(), programId);

        publishApproval(inCohort, programId, inCohortEnrollment);
        publishApproval(outOfCohort, programId, outOfCohortEnrollment);

        campaign(campaignId).andExpect(jsonPath("$.reachedCount").value(2)).andExpect(jsonPath("$.enrolledCount").value(1));
    }

    @Test
    void givenEndedCampaign_whenApproved_thenItDoesNotCount() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);
        send(post("/campaigns/" + campaignId + "/end"), director, null).andExpect(status().isOk());

        approve(prospect, programId);

        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(0));
    }

    @Test
    void givenFortyReachedAndSixEnrolled_whenReadingCampaign_thenConversionIsFifteenPercent() throws Exception {
        long campaignId = activeCampaign();
        for (int index = 0; index < 40; index++) {
            Student prospect = attributedProspect(campaignId);
            if (index < 6) {
                approve(prospect, programId);
            }
        }

        campaign(campaignId).andExpect(jsonPath("$.reachedCount").value(40)).andExpect(jsonPath("$.enrolledCount").value(6))
                .andExpect(jsonPath("$.conversionPercent").value(15.0));
    }

    @Test
    void givenCampaignWithoutReached_whenReadingCampaign_thenConversionIsNullNotZero() throws Exception {
        long campaignId = activeCampaign();

        campaign(campaignId).andExpect(jsonPath("$.reachedCount").value(0)).andExpect(jsonPath("$.enrolledCount").value(0))
                .andExpect(jsonPath("$.conversionPercent").value(nullValue()));
    }

    @Test
    void givenCampaigns_whenListing_thenEachItemCarriesItsOwnMetrics() throws Exception {
        long withActivity = activeCampaign();
        long withoutActivity = activeCampaign(OTHER_PROMOTION, programId, null, "2030-03-01", "2030-06-30");
        approve(attributedProspect(withActivity), programId);
        attributedProspect(withActivity);

        String response = send(get("/campaigns"), director, null).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        for (tools.jackson.databind.JsonNode item : objectMapper.readTree(response).get("items")) {
            if (item.get("id").asLong() == withActivity) {
                assertThat(item.get("reachedCount").asLong()).isEqualTo(2);
                assertThat(item.get("enrolledCount").asLong()).isEqualTo(1);
                assertThat(item.get("conversionPercent").asDouble()).isEqualTo(50.0);
            }
            if (item.get("id").asLong() == withoutActivity) {
                assertThat(item.get("reachedCount").asLong()).isZero();
                assertThat(item.get("conversionPercent").isNull()).isTrue();
            }
        }
    }

    @Test
    void givenApprovedEnrollmentWithActiveCampaign_whenReserving_thenCostGoesToCampaignsLineOnly() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);

        long enrollmentId = approve(prospect, programId);

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("100.00");
        assertThat(netReserved(scholarshipsBudgetId)).isEqualByComparingTo("0.00");
        assertThat(netReserved(individualOffersBudgetId)).isEqualByComparingTo("0.00");
        assertThat(jdbc.queryForObject("select amount from campaign_enrollment_reservation where campaign_id = ? and program_enrollment_id = ?",
                BigDecimal.class, campaignId, enrollmentId)).isEqualByComparingTo("100.00");
    }

    @Test
    void givenSameApprovalPublishedTwice_whenReserving_thenItReservesOnce() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);

        publishApproval(prospect, programId, 900_001L);
        publishApproval(prospect, programId, 900_001L);

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("100.00");
    }

    @Test
    void givenReservedEnrollment_whenItIsWithdrawn_thenReservationIsReleasedAndBalanceReturns() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);
        long enrollmentId = approve(prospect, programId);

        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(prospect.getId(), enrollmentId));

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("0.00");
        assertThat(jdbc.queryForObject("select released_at from campaign_enrollment_reservation where program_enrollment_id = ?", Object.class, enrollmentId))
                .isNotNull();
    }

    @Test
    void givenEnrollmentWithdrawnTwice_whenReleasing_thenItReleasesOnce() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);
        long enrollmentId = approve(prospect, programId);

        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(prospect.getId(), enrollmentId));
        eventPublisher.publishEvent(ProgramEnrollmentWithdrawnEvent.withdrawn(prospect.getId(), enrollmentId));

        assertThat(ledgerTotal(campaignsBudgetId, "RELEASE")).isEqualByComparingTo("100.00");
    }

    @Test
    void givenApprovalInApril_whenReserving_thenOnlyTheNineInstallmentsLeftInTheYearAreReserved() throws Exception {
        long campaignId = activeCampaign();
        Student prospect = attributedProspect(campaignId);
        doAnswer(call -> DiscountCostEstimate.estimated(Money.of(BigDecimal.valueOf(100L * call.<DiscountCostQuery>getArgument(0).coveredInstallments()), Currency.ARS)))
                .when(catalogPort).estimateCost(any());

        approve(prospect, programId);

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("900.00");
    }

    @Test
    void givenCostAboveTheCampaignsBalance_whenReserving_thenNothingIsReservedRejectionIsRecordedAndEnrollmentStillCounts() throws Exception {
        long campaignId = activeCampaign();
        stubCost("1500.00");
        Student prospect = attributedProspect(campaignId);

        approve(prospect, programId);

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("0.00");
        assertThat(auditCount("CAMPAIGN_RESERVATION_REJECTED", campaignId)).isEqualTo(1);
        assertThat(rejectionTasks(prospect)).isEqualTo(1);
        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(1));
    }

    @Test
    void givenCampaignsLineAtTheCeiling_whenAnotherEnrollmentIsApproved_thenItIsRejectedWithoutReserving() throws Exception {
        long campaignId = activeCampaign();
        stubCost("1000.00");
        Student first = attributedProspect(campaignId);
        Student second = attributedProspect(campaignId);

        approve(first, programId);
        approve(second, programId);

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("1000.00");
        assertThat(auditCount("CAMPAIGN_RESERVATION_REJECTED", campaignId)).isEqualTo(1);
        assertThat(rejectionTasks(second)).isEqualTo(1);
    }

    @Test
    void givenNoCampaignsBudgetForTheYear_whenReserving_thenRejectionIsRecorded() throws Exception {
        long campaignId = activeCampaign();
        jdbc.update("delete from discount_budget_entry where budget_id = ?", campaignsBudgetId);
        jdbc.update("delete from discount_budget where id = ?", campaignsBudgetId);
        Student prospect = attributedProspect(campaignId);

        approve(prospect, programId);

        assertThat(auditCount("CAMPAIGN_RESERVATION_REJECTED", campaignId)).isEqualTo(1);
        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(1));
    }

    @Test
    void givenCostUnavailable_whenReserving_thenNothingIsReservedAndNoRejectionIsRecorded() throws Exception {
        long campaignId = activeCampaign();
        doReturn(DiscountCostEstimate.withoutCost(DiscountCostEstimate.Status.NO_EFFECTIVE_PRICE)).when(catalogPort).estimateCost(any());
        Student prospect = attributedProspect(campaignId);

        approve(prospect, programId);

        assertThat(netReserved(campaignsBudgetId)).isEqualByComparingTo("0.00");
        assertThat(auditCount("CAMPAIGN_RESERVATION_REJECTED", campaignId)).isZero();
        campaign(campaignId).andExpect(jsonPath("$.enrolledCount").value(1));
    }
}
