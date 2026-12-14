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

    private String body(String category, int year, int quarter, String limit) {
        return "{\"category\":\"" + category + "\",\"year\":" + year + ",\"quarter\":" + quarter
                + ",\"limit\":{\"amount\":\"" + limit + "\",\"currency\":\"ARS\"}}";
    }

    private ResultActions create(String token, String category, int year, int quarter, String limit) throws Exception {
        return mockMvc.perform(post("/discount-budgets").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body(category, year, quarter, limit)));
    }

    private long createBudget(String category, int year, int quarter, String limit) throws Exception {
        String response = create(directorToken, category, year, quarter, limit).andExpect(status().isCreated())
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
        String response = create(directorToken, "ENROLLMENT_FEE", nextYear, 2, "1500000.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("ENROLLMENT_FEE"))
                .andExpect(jsonPath("$.periodStart").value(nextYear + "-04-01"))
                .andExpect(jsonPath("$.periodEnd").value(nextYear + "-06-30"))
                .andExpect(jsonPath("$.limit.amount").value("1500000.00"))
                .andExpect(jsonPath("$.reserved.amount").value("0.00"))
                .andExpect(jsonPath("$.consumed.amount").value("0.00"))
                .andExpect(jsonPath("$.exceeded.amount").value("0.00"))
                .andExpect(jsonPath("$.remaining.amount").value("1500000.00")).andReturn().getResponse().getContentAsString();
        long budgetId = objectMapper.readTree(response).get("id").asLong();

        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DISCOUNT_BUDGET_CREATED'"
                + " and entity_type = 'DISCOUNT_BUDGET' and entity_id = ?", Long.class, budgetId)).isEqualTo(1L);
    }

    @Test
    void onlyTheDirectorCanCreateOrChangeABudget() throws Exception {
        create(administrativeToken, "COURSE", nextYear, 1, "100.00").andExpect(status().isForbidden());
        create(preceptorToken, "COURSE", nextYear, 1, "100.00").andExpect(status().isForbidden());
        create(teacherToken, "COURSE", nextYear, 1, "100.00").andExpect(status().isForbidden());
        long budgetId = createBudget("COURSE", nextYear, 1, "100.00");

        mockMvc.perform(put("/discount-budgets/" + budgetId).header("Authorization", "Bearer " + administrativeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":{\"amount\":\"200.00\",\"currency\":\"ARS\"},\"version\":0}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void readersSeeTheBudgetsAndTeachersDoNot() throws Exception {
        long budgetId = createBudget("COURSE", nextYear, 1, "100.00");

        for (String token : List.of(administrativeToken, preceptorToken)) {
            mockMvc.perform(get("/discount-budgets/" + budgetId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/discount-budgets").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void aSecondBudgetForTheSameCategoryAndQuarterIsRejectedButOtherCategoriesAndQuartersAreFine() throws Exception {
        createBudget("COURSE", nextYear, 1, "100.00");

        create(directorToken, "COURSE", nextYear, 1, "300.00").andExpect(status().isConflict());
        create(directorToken, "COURSE", nextYear, 2, "300.00").andExpect(status().isCreated());
        create(directorToken, "FULL_PAYMENT", nextYear, 1, "300.00").andExpect(status().isCreated());
    }

    @Test
    void invalidPeriodsAndLimitsAreRejected() throws Exception {
        create(directorToken, "COURSE", nextYear, 5, "100.00").andExpect(status().isBadRequest());
        create(directorToken, "COURSE", 1999, 1, "100.00").andExpect(status().isBadRequest());
        create(directorToken, "COURSE", nextYear, 1, "0.00").andExpect(status().isUnprocessableEntity());
        create(directorToken, "COURSE", nextYear, 1, "-5.00").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void detailShowsTheLimitReservedConsumedExceededAndTheRemainingFromTheMovements() throws Exception {
        long budgetId = createBudget("SCHOLARSHIP_INSTALLMENTS", nextYear, 3, "500.00");
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "300.00", false, null);
        record(budgetId, DiscountBudgetEntryType.CONSUMPTION, "100.00", false, null);
        record(budgetId, DiscountBudgetEntryType.RESERVATION, "250.00", true, "Caso especial aprobado");

        mockMvc.perform(authorized(get("/discount-budgets/" + budgetId))).andExpect(status().isOk())
                .andExpect(jsonPath("$.limit.amount").value("500.00"))
                .andExpect(jsonPath("$.reserved.amount").value("200.00"))
                .andExpect(jsonPath("$.consumed.amount").value("100.00"))
                .andExpect(jsonPath("$.exceeded.amount").value("250.00"))
                .andExpect(jsonPath("$.remaining.amount").value("200.00"))
                .andExpect(jsonPath("$.createdByName").isNotEmpty());
        mockMvc.perform(authorized(get("/discount-budgets/" + (budgetId + 9999)))).andExpect(status().isNotFound());
    }

    @Test
    void changingTheLimitChecksTheVersionTheCommittedAmountAndIsAudited() throws Exception {
        long budgetId = createBudget("COURSE", nextYear, 4, "500.00");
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
        long courseQ1 = createBudget("COURSE", nextYear, 1, "100.00");
        long courseQ2 = createBudget("COURSE", nextYear, 2, "300.00");
        long fullQ1 = createBudget("FULL_PAYMENT", nextYear, 1, "200.00");
        long retentionQ3 = createBudget("RETENTION", nextYear, 3, "400.00");
        long feeQ4 = createBudget("ENROLLMENT_FEE", nextYear, 4, "50.00");
        record(courseQ2, DiscountBudgetEntryType.RESERVATION, "280.00", false, null);

        JsonNode firstPage = json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear,
                "sort", "limit,desc", "size", "2")));
        assertThat(ids(firstPage)).containsExactly(retentionQ3, courseQ2);
        assertThat(firstPage.get("totalElements").asLong()).isEqualTo(5);
        JsonNode secondPage = json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear,
                "sort", "limit,desc", "size", "2", "page", "1")));
        assertThat(ids(secondPage)).containsExactly(fullQ1, courseQ1);

        assertThat(ids(json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear, "categories",
                "COURSE", "sort", "period,asc"))))).containsExactly(courseQ1, courseQ2);
        assertThat(ids(json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear, "quarters",
                "1", "quarters", "4", "sort", "category,asc"))))).containsExactly(courseQ1, feeQ4, fullQ1);
        assertThat(ids(json(mockMvc.perform(authorized(get("/discount-budgets"), "years", "" + nextYear, "limitFrom",
                "150", "limitTo", "350", "sort", "remaining,asc"))))).containsExactly(courseQ2, fullQ1);
        mockMvc.perform(authorized(get("/discount-budgets"), "sort", "unknown,asc")).andExpect(status().isBadRequest());
        mockMvc.perform(authorized(get("/discount-budgets"), "sort", "limit,sideways")).andExpect(status().isBadRequest());
    }

    @Test
    void facetsCountEachColumnApplyingTheOtherFiltersButNotItsOwn() throws Exception {
        createBudget("COURSE", nextYear, 1, "100.00");
        createBudget("COURSE", nextYear, 2, "300.00");
        createBudget("FULL_PAYMENT", nextYear, 1, "200.00");
        createBudget("RETENTION", nextYear, 3, "400.00");

        JsonNode all = json(mockMvc.perform(authorized(get("/discount-budgets/facets"), "years", "" + nextYear)));
        assertThat(all.get("total").asLong()).isEqualTo(4);
        assertThat(facetCount(all, "category", "COURSE")).isEqualTo(2);
        assertThat(facetCount(all, "category", "ENROLLMENT_FEE")).isZero();
        assertThat(facetCount(all, "year", "" + nextYear)).isEqualTo(1 + 3);

        JsonNode cascaded = json(mockMvc.perform(authorized(get("/discount-budgets/facets"), "years", "" + nextYear,
                "categories", "COURSE", "quarters", "1")));
        assertThat(cascaded.get("total").asLong()).isEqualTo(1);
        assertThat(facetCount(cascaded, "category", "COURSE")).isEqualTo(1);
        assertThat(facetCount(cascaded, "category", "FULL_PAYMENT")).isEqualTo(1);
        assertThat(facetCount(cascaded, "quarter", "1")).isEqualTo(1);
        assertThat(facetCount(cascaded, "quarter", "2")).isEqualTo(1);
        assertThat(facetCount(cascaded, "quarter", "3")).isZero();
    }

    @Test
    void entriesArePaginatedFilteredSortedAndFacetedAndTheTotalsMatchTheirSum() throws Exception {
        long budgetId = createBudget("COURSE", nextYear, 1, "1000.00");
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
