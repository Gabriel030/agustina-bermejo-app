package com.red_escuela.backend.crm.offer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.crm.offer.usecase.ExpireDiscountOffersUseCase;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountOfferKind;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.time.MutableClock;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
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
class DiscountOfferIT extends AbstractOverdueContactIT {

    private static final long GRANTABLE_DEFINITION = 7001L;
    private static final long NOT_GRANTABLE_DEFINITION = 7002L;
    private static final long INDIVIDUAL_DEFINITION = 7003L;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ExpireDiscountOffersUseCase expireDiscountOffers;

    @Autowired private DiscountCatalogPort catalogPort;
    @Autowired private PermissionSnapshotCache permissionSnapshotCache;

    private String director;
    private String otherDirector;
    private String administrative;
    private String teacher;
    private String subdirector;
    private String student;
    private BigDecimal cost = new BigDecimal("400.00");

    @BeforeEach
    void stubCatalog() {
        cleanOffers();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2027, 5, 10), LocalTime.of(10, 0)));
        director = token("DIRECTOR");
        otherDirector = token("DIRECTOR");
        administrative = token("ADMINISTRATIVO");
        teacher = token("DOCENTE");
        subdirector = token("SUBDIRECTOR");
        jdbc.update("insert into role_permission (role, permission_id) select 'SUBDIRECTOR', id from permission where code = 'crm.approve_discount_offer'");
        permissionSnapshotCache.invalidate();
        student = token("ALUMNO");
        DiscountCatalogItem grantable = new DiscountCatalogItem(GRANTABLE_DEFINITION, "Beca parcial", DiscountBudgetCategory.INSTALLMENTS,
                Optional.empty(), Optional.empty(), Optional.of(DiscountOfferKind.SCHOLARSHIP));
        DiscountCatalogItem notGrantable = new DiscountCatalogItem(NOT_GRANTABLE_DEFINITION, "Pago anual", DiscountBudgetCategory.INSTALLMENTS,
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("10")))), Optional.empty(), Optional.empty());
        DiscountCatalogItem individual = new DiscountCatalogItem(INDIVIDUAL_DEFINITION, "Descuento individual", DiscountBudgetCategory.INSTALLMENTS,
                Optional.empty(), Optional.empty(), Optional.of(DiscountOfferKind.INDIVIDUAL));
        doReturn(List.of(grantable, notGrantable, individual)).when(catalogPort).listAvailable(DiscountBudgetCategory.INSTALLMENTS);
        doReturn(List.of()).when(catalogPort).listAvailable(DiscountBudgetCategory.RETENTION);
        doAnswer(call -> DiscountCostEstimate.estimated(Money.of(cost, Currency.ARS))).when(catalogPort).estimateCost(any());
    }

    @AfterEach
    void cleanOffers() {
        jdbc.update("delete from role_permission where role = 'SUBDIRECTOR' and permission_id = (select id from permission where code = 'crm.approve_discount_offer')");
        jdbc.update("update discount_offer_approval_threshold_setting set threshold_share = 1");
        permissionSnapshotCache.invalidate();
        jdbc.update("delete from discount_offer");
        jdbc.update("delete from discount_budget_entry");
        jdbc.update("delete from discount_budget");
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

    private long createBudget(String line, String limit) throws Exception {
        LocalDate today = LocalDate.now(MutableClock.INSTANCE);
        String response = send(post("/discount-budgets"), director, "{\"line\":\"" + line + "\",\"year\":" + today.getYear()
                + ",\"limit\":{\"amount\":\"" + limit + "\",\"currency\":\"ARS\"}}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Student prospect() {
        Student prospect = newStudent();
        jdbc.update("update student set onboarding_status = 'PROSPECTO' where id = ?", prospect.getId());
        return prospect;
    }

    private String requestBody(Student prospect, long definitionId) {
        long courseId = newCourseEnrollment(prospect).getCourse().getId();
        return "{\"studentId\":" + prospect.getId() + ",\"category\":\"SCHOLARSHIP_INSTALLMENTS\",\"discountDefinitionId\":" + definitionId
                + ",\"courseId\":" + courseId + ",\"terms\":{\"percent\":50},\"coveredInstallments\":4}";
    }

    private long requestOffer(Student prospect) throws Exception {
        String response = send(post("/discount-offers"), administrative, requestBody(prospect, GRANTABLE_DEFINITION))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String decision(long offerId) throws Exception {
        long version = objectMapper.readTree(send(get("/discount-offers/" + offerId), director, null).andReturn().getResponse()
                .getContentAsString()).get("version").asLong();
        return "{\"version\":" + version + ",\"reason\":\"Motivo de prueba\"}";
    }

    private BigDecimal reserved(long budgetId) throws Exception {
        String response = send(get("/discount-budgets/" + budgetId), director, null).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        return new BigDecimal(objectMapper.readTree(response).get("reserved").get("amount").asString());
    }

    @Test
    void requestedOfferCarriesTheEstimatedCostAndTheCategoryBalance() throws Exception {
        createBudget("SCHOLARSHIPS", "1000.00");
        Student prospect = prospect();

        send(post("/discount-offers"), administrative, requestBody(prospect, GRANTABLE_DEFINITION)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED")).andExpect(jsonPath("$.estimatedCost.amount").value("400.00"))
                .andExpect(jsonPath("$.categoryBalance.amount").value("1000.00")).andExpect(jsonPath("$.overBudget").value(false))
                .andExpect(jsonPath("$.termsPercent").value(50.0));
    }

    @Test
    void estimateShowsTheCostAndTheBalanceBeforeRequesting() throws Exception {
        createBudget("SCHOLARSHIPS", "300.00");
        Student prospect = prospect();
        long courseId = newCourseEnrollment(prospect).getCourse().getId();

        send(post("/discount-offers/estimate"), administrative, "{\"category\":\"SCHOLARSHIP_INSTALLMENTS\",\"discountDefinitionId\":"
                + GRANTABLE_DEFINITION + ",\"courseId\":" + courseId + ",\"terms\":{\"percent\":50}}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.estimatedCost.amount").value("400.00"))
                .andExpect(jsonPath("$.categoryBalance.amount").value("300.00")).andExpect(jsonPath("$.overBudget").value(true));
    }

    @Test
    void aDiscountOutsideTheCatalogIsNotEligibleAndOneOfAnotherTypeIsNotOfferable() throws Exception {
        Student prospect = prospect();

        send(post("/discount-offers"), administrative, requestBody(prospect, NOT_GRANTABLE_DEFINITION)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_TYPE_NOT_OFFERABLE"));
        send(post("/discount-offers/estimate"), administrative, "{\"category\":\"SCHOLARSHIP_INSTALLMENTS\",\"discountDefinitionId\":" + NOT_GRANTABLE_DEFINITION + ",\"programId\":1,\"terms\":{\"percent\":50}}")
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_TYPE_NOT_OFFERABLE"));
        send(post("/discount-offers"), administrative, requestBody(prospect, 999L)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_NOT_ELIGIBLE"));
    }

    @Test
    void aSecondOpenOfferOfTheSameCategoryIsRejected() throws Exception {
        createBudget("SCHOLARSHIPS", "1000.00");
        Student prospect = prospect();
        requestOffer(prospect);

        send(post("/discount-offers"), administrative, requestBody(prospect, GRANTABLE_DEFINITION)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_ALREADY_OPEN"));
    }

@Test
void anIndividualDiscountReservesTheIndividualOffersLineAndNotTheScholarships() throws Exception {
    long scholarshipsId = createBudget("SCHOLARSHIPS", "1000.00");
    long individualOffersId = createBudget("INDIVIDUAL_OFFERS", "1000.00");
    long offerId = objectMapper.readTree(send(post("/discount-offers"), administrative, requestBody(prospect(), INDIVIDUAL_DEFINITION))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

    send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isOk());

    assertThat(reserved(individualOffersId)).isEqualByComparingTo("400.00");
    assertThat(reserved(scholarshipsId)).isEqualByComparingTo("0.00");
}

@Test
void aScholarshipReservesTheScholarshipsLineAndNotTheIndividualOffers() throws Exception {
    long scholarshipsId = createBudget("SCHOLARSHIPS", "1000.00");
    long individualOffersId = createBudget("INDIVIDUAL_OFFERS", "1000.00");
    long offerId = requestOffer(prospect());

    send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isOk());

    assertThat(reserved(scholarshipsId)).isEqualByComparingTo("400.00");
    assertThat(reserved(individualOffersId)).isEqualByComparingTo("0.00");
}

    private long requestOfferWithPercent(String percent) throws Exception {
        Student prospect = prospect();
        long courseId = newCourseEnrollment(prospect).getCourse().getId();
        String body = "{\"studentId\":" + prospect.getId() + ",\"category\":\"SCHOLARSHIP_INSTALLMENTS\",\"discountDefinitionId\":" + GRANTABLE_DEFINITION
                + ",\"courseId\":" + courseId + ",\"terms\":{\"percent\":" + percent + "},\"coveredInstallments\":4}";
        String response = send(post("/discount-offers"), administrative, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private void configureThreshold(String percent) throws Exception {
        send(put("/discount-offers/approval-threshold"), director, "{\"thresholdPercent\":" + percent + "}").andExpect(status().isOk());
    }

    @Test
    void anOfferUpToTheThresholdIsApprovedByWhoHoldsTheOfferPermissionAndRecordsWhoApproved() throws Exception {
        createBudget("SCHOLARSHIPS", "1000.00");
        configureThreshold("20");
        long offerId = requestOfferWithPercent("15");

        send(post("/discount-offers/" + offerId + "/approve"), subdirector, decision(offerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        assertThat(jdbc.queryForObject("select decided_by_person_id from discount_offer where id = ?", Long.class, offerId)).isNotNull();
    }

    @Test
    void anOfferExactlyAtTheThresholdIsApprovedByWhoHoldsTheOfferPermission() throws Exception {
        createBudget("SCHOLARSHIPS", "1000.00");
        configureThreshold("20");
        long offerId = requestOfferWithPercent("20");

        send(post("/discount-offers/" + offerId + "/approve"), subdirector, decision(offerId)).andExpect(status().isOk());
    }

    @Test
    void anOfferAboveTheThresholdStaysPendingForTheDirectorWhenApprovedByWhoOnlyHoldsTheOfferPermission() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", "1000.00");
        configureThreshold("20");
        long offerId = requestOfferWithPercent("25");

        send(post("/discount-offers/" + offerId + "/approve"), subdirector, decision(offerId)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_ABOVE_APPROVAL_THRESHOLD"));

        assertThat(jdbc.queryForObject("select status from discount_offer where id = ?", String.class, offerId)).isEqualTo("REQUESTED");
        assertThat(reserved(budgetId)).isEqualByComparingTo("0.00");
        send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void theThresholdIsReadableAndOnlyTheDirectorCanChangeIt() throws Exception {
        send(get("/discount-offers/approval-threshold"), director, null).andExpect(status().isOk()).andExpect(jsonPath("$.thresholdPercent").value(100));
        send(put("/discount-offers/approval-threshold"), subdirector, "{\"thresholdPercent\":20}").andExpect(status().isForbidden());
        configureThreshold("20");
        send(get("/discount-offers/approval-threshold"), subdirector, null).andExpect(status().isOk()).andExpect(jsonPath("$.thresholdPercent").value(20));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DISCOUNT_OFFER_THRESHOLD_CHANGED' and before_value = 'thresholdPercent=100' and after_value = 'thresholdPercent=20'", Integer.class)).isEqualTo(1);
    }

    @Test
    void aThresholdOutsideZeroToOneHundredIsRejected() throws Exception {
        send(put("/discount-offers/approval-threshold"), director, "{\"thresholdPercent\":101}").andExpect(status().isBadRequest());
        send(put("/discount-offers/approval-threshold"), director, "{\"thresholdPercent\":-1}").andExpect(status().isBadRequest());
        send(put("/discount-offers/approval-threshold"), director, "{\"thresholdPercent\":0}").andExpect(status().isOk());
        send(put("/discount-offers/approval-threshold"), director, "{\"thresholdPercent\":100}").andExpect(status().isOk());
    }

    @Test
    void approvingReservesTheEstimatedCostAndTheRequesterCannotDecide() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", "1000.00");
        long offerId = requestOffer(prospect());

        send(post("/discount-offers/" + offerId + "/approve"), administrative, decision(offerId)).andExpect(status().isForbidden());
        send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.reservedAsException").value(false))
                .andExpect(jsonPath("$.expiresAt").value("2027-06-09T10:00:00"));

        assertThat(reserved(budgetId)).isEqualByComparingTo("400.00");
        send(post("/discount-offers/" + offerId + "/approve"), otherDirector, decision(offerId)).andExpect(status().isConflict());
    }

    @Test
    void anOfferOverTheBalanceNeedsAnExceptionWithReasonAndIsMarkedAsSuch() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", "100.00");
        long offerId = requestOffer(prospect());

        send(get("/discount-offers/" + offerId), director, null).andExpect(jsonPath("$.overBudget").value(true));
        send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_OVER_BUDGET"));
        send(post("/discount-offers/" + offerId + "/approve-exception"), director,
                "{\"version\":" + objectMapper.readTree(send(get("/discount-offers/" + offerId), director, null).andReturn().getResponse()
                        .getContentAsString()).get("version").asLong() + "}").andExpect(status().isConflict());
        send(post("/discount-offers/" + offerId + "/approve-exception"), administrative, decision(offerId)).andExpect(status().isForbidden());
        send(post("/discount-offers/" + offerId + "/approve-exception"), director, decision(offerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.reservedAsException").value(true));

        send(get("/discount-budgets/" + budgetId + "/entries"), director, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].exception").value(true)).andExpect(jsonPath("$.items[0].type").value("RESERVATION"));
        send(get("/discount-budgets/" + budgetId), director, null).andExpect(jsonPath("$.exceeded.amount").value("400.00"));
    }

    @Test
    void approvingWithoutABudgetForTheLineIsRejected() throws Exception {
        long offerId = requestOffer(prospect());

        send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_BUDGET_MISSING"));
    }

    @Test
    void rejectingNeedsAReasonAndReservesNothing() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", "1000.00");
        long offerId = requestOffer(prospect());

        send(post("/discount-offers/" + offerId + "/reject"), director, "{\"version\":0}").andExpect(status().isConflict());
        send(post("/discount-offers/" + offerId + "/reject"), director, decision(offerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        assertThat(reserved(budgetId)).isEqualByComparingTo("0.00");
    }

    @Test
    void anApprovedOfferExpiresAndReleasesTheReservationOnlyOnce() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", "1000.00");
        long offerId = requestOffer(prospect());
        send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isOk());

        MutableClock.INSTANCE.advance(Duration.ofDays(29));
        assertThat(expireDiscountOffers.expireDiscountOffers()).isZero();
        MutableClock.INSTANCE.advance(Duration.ofDays(2));
        assertThat(expireDiscountOffers.expireDiscountOffers()).isEqualTo(1);
        assertThat(expireDiscountOffers.expireDiscountOffers()).isZero();

        send(get("/discount-offers/" + offerId), director, null).andExpect(jsonPath("$.status").value("EXPIRED"));
        assertThat(reserved(budgetId)).isEqualByComparingTo("0.00");
        send(get("/discount-budgets/" + budgetId + "/entries"), director, null).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void markingTheProspectAsLostCancelsItsOpenOffersAndReleasesTheReservation() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", "1000.00");
        Student prospect = prospect();
        long offerId = requestOffer(prospect);
        send(post("/discount-offers/" + offerId + "/approve"), director, decision(offerId)).andExpect(status().isOk());
        assertThat(reserved(budgetId)).isEqualByComparingTo("400.00");

        String followUp = send(get("/prospects/" + prospect.getId() + "/follow-up"), director, null).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString();
        long version = objectMapper.readTree(followUp).get("version").asLong();
        send(put("/prospects/" + prospect.getId() + "/follow-up"), director,
                "{\"stage\":\"LOST\",\"lossReason\":\"OTHER\",\"version\":" + version + "}").andExpect(status().isOk());

        send(get("/discount-offers/" + offerId), director, null).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(reserved(budgetId)).isEqualByComparingTo("0.00");
        send(post("/discount-offers"), administrative, requestBody(prospect, GRANTABLE_DEFINITION)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISCOUNT_OFFER_PROSPECT_LOST"));
    }

    @Test
    void listingIsPaginatedFilterableAndNotAvailableToTeachersOrStudents() throws Exception {
        createBudget("SCHOLARSHIPS", "1000.00");
        long first = requestOffer(prospect());
        requestOffer(prospect());
        send(post("/discount-offers/" + first + "/reject"), director, decision(first)).andExpect(status().isOk());

        send(get("/discount-offers").param("size", "1"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.totalElements").value(2));
        send(get("/discount-offers").param("statuses", "REJECTED"), administrative, null).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(first));
        send(get("/discount-offers/facets"), administrative, null).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.status[?(@.value=='REQUESTED')].count").value(1));
        send(get("/discount-offers").param("sort", "nothing,asc"), administrative, null).andExpect(status().isBadRequest());
        send(get("/discount-offers"), teacher, null).andExpect(status().isForbidden());
        send(get("/discount-offers"), student, null).andExpect(status().isForbidden());
    }
}
