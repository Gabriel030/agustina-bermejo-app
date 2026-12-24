package com.red_escuela.backend.crm.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetLedger;
import com.red_escuela.backend.crm.budget.specialist.RecordDiscountBudgetEntryCommand;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class DiscountBudgetControllerIT extends AbstractIntegrationTest {

    private static final AtomicInteger NEXT_YEAR = new AtomicInteger();

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwtService;
    @Autowired private RoleRepository roleRepository;
    @Autowired private DiscountBudgetLedger ledger;

    private Person director;
    private String directorToken;
    private String administrativeToken;
    private String preceptorToken;
    private String teacherToken;
    private int nextYear;

    @BeforeEach
    void createStaff() {
        nextYear = 2040 + NEXT_YEAR.getAndIncrement();
        transactions.executeWithoutResult(status -> {
            director = persistPerson("DIRECTOR");
            directorToken = jwtService.generateAccessToken(director);
            administrativeToken = jwtService.generateAccessToken(persistPerson("ADMINISTRATIVO"));
            preceptorToken = jwtService.generateAccessToken(persistPerson("PRECEPTOR"));
            teacherToken = jwtService.generateAccessToken(persistPerson("DOCENTE"));
        });
    }

    private String body(String line, int year, String limit) {
        return "{\"line\":\"" + line + "\",\"year\":" + year
                + ",\"limit\":{\"amount\":\"" + limit + "\",\"currency\":\"ARS\"}}";
    }

    private ResultActions create(String token, String line, int year, String limit) throws Exception {
        return mockMvc.perform(post("/discount-budgets").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body(line, year, limit)));
    }

    private long createBudget(String line, int year, String limit) throws Exception {
        String response = create(directorToken, line, year, limit).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private void record(long budgetId, DiscountBudgetEntryType type, String amount, boolean exception, String reason) {
        ledger.record(new RecordDiscountBudgetEntryCommand(budgetId, type,
                Money.of(new BigDecimal(amount), Currency.ARS), exception, reason, director.getId()));
    }

    private MockHttpServletRequestBuilder authorized(MockHttpServletRequestBuilder request, String... params) {
        request.header("Authorization", "Bearer " + directorToken);
        for (int index = 0; index + 1 < params.length; index += 2) {
            request.param(params[index], params[index + 1]);
        }
        return request;
    }

    private JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }

    private long facetCount(JsonNode facets, String column, String value) {
        for (JsonNode entry : facets.get(column)) {
            if (value.equals(entry.get("value").asString())) {
                return entry.get("count").asLong();
            }
        }
        throw new AssertionError("Missing facet value " + value + " in " + column);
    }

    @Test
    void directorCreatesABudgetWithItsPeriodAndItIsAudited() throws Exception {
        String response = create(directorToken, "CAMPAIGNS", nextYear, "1500000.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.line").value("CAMPAIGNS"))
                .andExpect(jsonPath("$.periodStart").value(nextYear + "-01-01"))
                .andExpect(jsonPath("$.periodEnd").value(nextYear + "-12-31"))
                .andExpect(jsonPath("$.limit.amount").value("1500000.00"))
                .andExpect(jsonPath("$.reserved.amount").value("0.00"))
                .andExpect(jsonPath("$.consumed.amount").value("0.00"))
                .andExpect(jsonPath("$.exceeded.amount").value("0.00"))
                .andExpect(jsonPath("$.remaining.amount").value("1500000.00"))
                .andExpect(jsonPath("$.discountRate").doesNotExist())
                .andExpect(jsonPath("$.totalDiscountRate").doesNotExist()).andReturn().getResponse().getContentAsString();
        long budgetId = objectMapper.readTree(response).get("id").asLong();

        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DISCOUNT_BUDGET_CREATED'"
                + " and entity_type = 'DISCOUNT_BUDGET' and entity_id = ?", Long.class, budgetId)).isEqualTo(1L);
    }

    @Test
    void onlyTheDirectorCanCreateOrChangeABudget() throws Exception {
        create(administrativeToken, "SCHOLARSHIPS", nextYear, "100.00").andExpect(status().isForbidden());
        create(preceptorToken, "SCHOLARSHIPS", nextYear, "100.00").andExpect(status().isForbidden());
        create(teacherToken, "SCHOLARSHIPS", nextYear, "100.00").andExpect(status().isForbidden());
        long budgetId = createBudget("SCHOLARSHIPS", nextYear, "100.00");

        mockMvc.perform(put("/discount-budgets/" + budgetId).header("Authorization", "Bearer " + administrativeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":{\"amount\":\"200.00\",\"currency\":\"ARS\"},\"version\":0}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void readersSeeTheBudgetsAndTeachersDoNot() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", nextYear, "100.00");

        for (String token : List.of(administrativeToken, preceptorToken)) {
            mockMvc.perform(get("/discount-budgets/" + budgetId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/discount-budgets").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void aSecondBudgetForTheSameLineAndYearIsRejectedButOtherLinesAndYearsAreFine() throws Exception {
        createBudget("SCHOLARSHIPS", nextYear, "100.00");

        create(directorToken, "SCHOLARSHIPS", nextYear, "300.00").andExpect(status().isConflict());
        create(directorToken, "SCHOLARSHIPS", nextYear + 30, "300.00").andExpect(status().isCreated());
        create(directorToken, "CAMPAIGNS", nextYear, "300.00").andExpect(status().isCreated());
    }

@Test
void invalidYearsLinesAndLimitsAreRejected() throws Exception {
    create(directorToken, "SCHOLARSHIPS", 1999, "100.00").andExpect(status().isBadRequest());
    create(directorToken, "SCHOLARSHIPS", nextYear, "0.00").andExpect(status().isUnprocessableEntity());
    create(directorToken, "SCHOLARSHIPS", nextYear, "-5.00").andExpect(status().isUnprocessableEntity());
        create(directorToken, "COURSE", nextYear, "100.00").andExpect(status().isBadRequest());
}

    @Test
    void detailShowsTheLimitReservedConsumedExceededAndTheRemainingFromTheMovements() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", nextYear, "500.00");
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "300.00", false, null);
        record(budgetId, DiscountBudgetEntryType.CONSUMPTION, "100.00", false, null);
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "250.00", true, "Caso especial aprobado");

        mockMvc.perform(authorized(get("/discount-budgets/" + budgetId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.limit.amount").value("500.00"))
                .andExpect(jsonPath("$.reserved.amount").value("200.00"))
                .andExpect(jsonPath("$.consumed.amount").value("100.00"))
                .andExpect(jsonPath("$.exceeded.amount").value("250.00"))
                .andExpect(jsonPath("$.remaining.amount").value("200.00"))
                .andExpect(jsonPath("$.usageLevel").value("CEILING_REACHED"))
                .andExpect(jsonPath("$.createdByName").isNotEmpty());
        mockMvc.perform(authorized(get("/discount-budgets/" + (budgetId + 9999)))).andExpect(status().isNotFound());
    }

    @Test
    void detailShowsTheUsageLevelAsTheCommittedAmountGrows() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", nextYear, "1000.00");
        mockMvc.perform(authorized(get("/discount-budgets/" + budgetId))).andExpect(jsonPath("$.usageLevel").value("NORMAL"));

        record(budgetId, DiscountBudgetEntryType.RESERVATION, "800.00", false, null);

        mockMvc.perform(authorized(get("/discount-budgets/" + budgetId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.usageLevel").value("WARNING"));
    }

    @Test
    void changingTheLimitChecksTheVersionTheCommittedAmountAndIsAudited() throws Exception {
        long budgetId = createBudget("CAMPAIGNS", nextYear, "500.00");
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "300.00", false, null);
        record(budgetId, DiscountBudgetEntryType.CONSUMPTION, "100.00", false, null);

        mockMvc.perform(authorized(put("/discount-budgets/" + budgetId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":{\"amount\":\"299.99\",\"currency\":\"ARS\"},\"version\":0}"))
                .andExpect(status().isConflict());
        mockMvc.perform(authorized(put("/discount-budgets/" + budgetId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":{\"amount\":\"900.00\",\"currency\":\"ARS\"},\"version\":7}"))
                .andExpect(status().isConflict());
        mockMvc.perform(authorized(put("/discount-budgets/" + budgetId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":{\"amount\":\"900.00\",\"currency\":\"USD\"},\"version\":0}"))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(authorized(put("/discount-budgets/" + budgetId)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":{\"amount\":\"900.00\",\"currency\":\"ARS\"},\"version\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.limit.amount").value("900.00"))
                .andExpect(jsonPath("$.remaining.amount").value("600.00")).andExpect(jsonPath("$.version").value(1));

        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DISCOUNT_BUDGET_LIMIT_CHANGED'"
                + " and entity_id = ?", Long.class, budgetId)).isEqualTo(1L);
    }

@Test
void listingIsPaginatedFilteredAndSortedOnTheServer() throws Exception {
    int otherYear = nextYear + 30;
    long scholarships = createBudget("SCHOLARSHIPS", nextYear, "100.00");
    long campaigns = createBudget("CAMPAIGNS", nextYear, "300.00");
    long individualOffers = createBudget("INDIVIDUAL_OFFERS", nextYear, "200.00");
    long scholarshipsOtherYear = createBudget("SCHOLARSHIPS", otherYear, "400.00");
    long campaignsOtherYear = createBudget("CAMPAIGNS", otherYear, "50.00");
    record(campaigns, DiscountBudgetEntryType.RESERVATION, "280.00", false, null);

    JsonNode firstPage = json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear,
            "years", "" + otherYear, "sort", "limit,desc", "size", "2")));
    assertThat(ids(firstPage)).containsExactly(scholarshipsOtherYear, campaigns);
    assertThat(firstPage.get("totalElements").asLong()).isEqualTo(5);
    JsonNode secondPage = json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear,
            "years", "" + otherYear, "sort", "limit,desc", "size", "2", "page", "1")));
    assertThat(ids(secondPage)).containsExactly(individualOffers, scholarships);

    assertThat(ids(json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear,
            "years", "" + otherYear, "lines", "CAMPAIGNS", "sort", "period,asc"))))).containsExactly(campaigns, campaignsOtherYear);
    assertThat(ids(json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + otherYear, "sort",
            "line,asc"))))).containsExactly(campaignsOtherYear, scholarshipsOtherYear);
    assertThat(ids(json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear, "years",
            "" + otherYear, "limitFrom", "150", "limitTo", "350", "sort", "remaining,asc"))))).containsExactly(campaigns, individualOffers);
    mockMvc.perform(authorized(get("/discount-budgets"), "sort", "unknown,asc")).andExpect(status().isBadRequest());
    mockMvc.perform(authorized(get("/discount-budgets"), "sort", "limit,sideways")).andExpect(status().isBadRequest());
}

@Test
void facetsCountEachColumnApplyingTheOtherFiltersButNotItsOwn() throws Exception {
    int otherYear = nextYear + 30;
    createBudget("SCHOLARSHIPS", nextYear, "100.00");
    createBudget("CAMPAIGNS", nextYear, "300.00");
    createBudget("INDIVIDUAL_OFFERS", nextYear, "200.00");
    createBudget("CAMPAIGNS", otherYear, "400.00");

    JsonNode all = json(mockMvc.perform(authorized(get("/discount-budgets/facets"), "years", "" + nextYear,
            "years", "" + otherYear)));
    assertThat(all.get("total").asLong()).isEqualTo(4);
    assertThat(facetCount(all, "line", "CAMPAIGNS")).isEqualTo(2);
    assertThat(facetCount(all, "line", "SCHOLARSHIPS")).isEqualTo(1);
    assertThat(facetCount(all, "year", "" + nextYear)).isEqualTo(3);

    JsonNode cascaded = json(mockMvc.perform(authorized(get("/discount-budgets/facets"), "years", "" + nextYear,
            "years", "" + otherYear, "lines", "CAMPAIGNS")));
    assertThat(cascaded.get("total").asLong()).isEqualTo(2);
    assertThat(facetCount(cascaded, "line", "CAMPAIGNS")).isEqualTo(2);
    assertThat(facetCount(cascaded, "line", "INDIVIDUAL_OFFERS")).isEqualTo(1);
    assertThat(facetCount(cascaded, "year", "" + nextYear)).isEqualTo(1);
    assertThat(facetCount(cascaded, "year", "" + otherYear)).isEqualTo(1);
}

    @Test
    void entriesArePaginatedFilteredSortedAndFacetedAndTheTotalsMatchTheirSum() throws Exception {
        long budgetId = createBudget("SCHOLARSHIPS", nextYear, "1000.00");
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "400.00", false, null);
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "300.00", false, null);
        record(budgetId, DiscountBudgetEntryType.CONSUMPTION, "100.00", false, null);
        record(budgetId, DiscountBudgetEntryType.RELEASE, "50.00", false, null);
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "500.00", true, "Interesado con beca completa");

        String path = "/discount-budgets/" + budgetId + "/entries";
        JsonNode firstPage = json(mockMvc.perform(authorized(get(path), "sort", "amount,desc", "size", "2")));
        assertThat(firstPage.get("totalElements").asLong()).isEqualTo(5);
        assertThat(firstPage.get("items").get(0).get("amount").get("amount").asString())
                .isEqualTo("500.00");
        assertThat(firstPage.get("items").get(0).get("exception").asBoolean()).isTrue();
        assertThat(json(mockMvc.perform(authorized(get(path), "types", "RESERVATION", "exception", "false"))).get("items"))
                .hasSize(2);
        assertThat(json(mockMvc.perform(authorized(get(path), "reason", "BECA"))).get("items")).hasSize(1);
        assertThat(json(mockMvc.perform(authorized(get(path), "createdFrom", "2999-01-01"))).get("items")).isEmpty();

        JsonNode facets = json(mockMvc.perform(authorized(get(path + "/facets"), "exception", "false")));
        assertThat(facets.get("total").asLong()).isEqualTo(4);
        assertThat(facetCount(facets, "type", "RESERVATION")).isEqualTo(2);
        assertThat(facetCount(facets, "type", "CONSUMPTION")).isEqualTo(1);
        mockMvc.perform(authorized(get(path), "sort", "nothing,asc")).andExpect(status().isBadRequest());
        mockMvc.perform(authorized(get("/discount-budgets/" + (budgetId + 9999) + "/entries"))).andExpect(status().isNotFound());

        mockMvc.perform(authorized(get("/discount-budgets/" + budgetId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.reserved.amount").value("550.00"))
                .andExpect(jsonPath("$.consumed.amount").value("100.00"))
                .andExpect(jsonPath("$.exceeded.amount").value("500.00"))
                .andExpect(jsonPath("$.remaining.amount").value("350.00"));
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Person person = new Person();
        person.setUsername(roleName.toLowerCase() + suffix);
        person.setDni(Long.toString(Math.abs((long) suffix.hashCode())));
        person.setName("Persona " + roleName);
        person.setLastname("Presupuesto");
        person.setEmail(roleName.toLowerCase() + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        return person;
    }
}
