package com.red_escuela.backend.crm.budget;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class DiscountBudgetAnnualLinesMigrationTest {

    private static final String LAST_VERSION_BEFORE_LINES = "696";

    private static final Map<String, String> LINE_BY_CATEGORY = Map.of(
            "SCHOLARSHIP_INSTALLMENTS", "SCHOLARSHIPS",
            "ENROLLMENT_FEE", "CAMPAIGNS",
            "COURSE", "CAMPAIGNS",
            "RETENTION", "INDIVIDUAL_OFFERS",
            "FULL_PAYMENT", "INDIVIDUAL_OFFERS");

    private record SeededBudget(String category, int year, int quarter, String limit) {
    }

    private static final List<SeededBudget> SEEDED_BUDGETS = List.of(
            new SeededBudget("SCHOLARSHIP_INSTALLMENTS", 2026, 1, "100.00"),
            new SeededBudget("SCHOLARSHIP_INSTALLMENTS", 2026, 2, "200.00"),
            new SeededBudget("SCHOLARSHIP_INSTALLMENTS", 2027, 1, "500.00"),
            new SeededBudget("ENROLLMENT_FEE", 2026, 1, "50.00"),
            new SeededBudget("COURSE", 2026, 1, "70.00"),
            new SeededBudget("COURSE", 2026, 4, "25.50"),
            new SeededBudget("RETENTION", 2026, 3, "30.00"),
            new SeededBudget("FULL_PAYMENT", 2026, 4, "40.00"));

    @Test
    void quarterlyCategoryBudgetsBecomeAnnualLinesKeepingLimitsAndEntryTotals() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(LAST_VERSION_BEFORE_LINES)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            disableForeignKeys(jdbc);
            Map<String, BigDecimal> expectedLimits = new LinkedHashMap<>();
            Map<String, BigDecimal> expectedEntryTotals = new LinkedHashMap<>();
            int amountStep = 1;
            for (SeededBudget budget : SEEDED_BUDGETS) {
                Long budgetId = insertBudget(jdbc, budget);
                BigDecimal reservation = new BigDecimal(amountStep * 10 + ".25");
                BigDecimal consumption = new BigDecimal(amountStep + ".10");
                insertEntry(jdbc, budgetId, "RESERVATION", reservation);
                insertEntry(jdbc, budgetId, "CONSUMPTION", consumption);
                String key = LINE_BY_CATEGORY.get(budget.category()) + "/" + budget.year();
                expectedLimits.merge(key, new BigDecimal(budget.limit()), BigDecimal::add);
                expectedEntryTotals.merge(key, reservation.add(consumption), BigDecimal::add);
                amountStep++;
            }

            migrateToLatest(dataSource);

            Map<String, BigDecimal> actualLimits = new LinkedHashMap<>();
            jdbc.query("select budget_line, period_year, limit_amount from discount_budget",
                    rs -> {
                        actualLimits.put(rs.getString("budget_line") + "/" + rs.getInt("period_year"), rs.getBigDecimal("limit_amount"));
                    });
            Map<String, BigDecimal> actualEntryTotals = new LinkedHashMap<>();
            jdbc.query("select b.budget_line, b.period_year, sum(e.amount) as total from discount_budget_entry e "
                    + "join discount_budget b on b.id = e.budget_id group by b.budget_line, b.period_year",
                    rs -> {
                        actualEntryTotals.put(rs.getString("budget_line") + "/" + rs.getInt("period_year"), rs.getBigDecimal("total"));
                    });
            assertThat(actualLimits).hasSameSizeAs(expectedLimits);
            expectedLimits.forEach((key, limit) -> assertThat(actualLimits.get(key)).isEqualByComparingTo(limit));
            assertThat(actualEntryTotals).hasSameSizeAs(expectedEntryTotals);
            expectedEntryTotals.forEach((key, total) -> assertThat(actualEntryTotals.get(key)).isEqualByComparingTo(total));
            assertThat(jdbc.queryForObject("select count(*) from discount_budget_entry", Integer.class)).isEqualTo(SEEDED_BUDGETS.size() * 2);
        }
    }

    @Test
    void scholarshipsCampaignsAndIndividualOffersReceiveTheirSourceCategories() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(LAST_VERSION_BEFORE_LINES)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            disableForeignKeys(jdbc);
            insertBudget(jdbc, new SeededBudget("SCHOLARSHIP_INSTALLMENTS", 2026, 1, "100.00"));
            insertBudget(jdbc, new SeededBudget("ENROLLMENT_FEE", 2026, 1, "50.00"));
            insertBudget(jdbc, new SeededBudget("COURSE", 2026, 2, "70.00"));
            insertBudget(jdbc, new SeededBudget("RETENTION", 2026, 3, "30.00"));
            insertBudget(jdbc, new SeededBudget("FULL_PAYMENT", 2026, 4, "40.00"));

            migrateToLatest(dataSource);

            assertThat(jdbc.queryForObject("select limit_amount from discount_budget where budget_line = 'SCHOLARSHIPS'", BigDecimal.class))
                    .isEqualByComparingTo("100.00");
            assertThat(jdbc.queryForObject("select limit_amount from discount_budget where budget_line = 'CAMPAIGNS'", BigDecimal.class))
                    .isEqualByComparingTo("120.00");
            assertThat(jdbc.queryForObject("select limit_amount from discount_budget where budget_line = 'INDIVIDUAL_OFFERS'", BigDecimal.class))
                    .isEqualByComparingTo("70.00");
        }
    }

    @Test
    void mergedYearGetsTheWholeYearAsPeriodAndOffersFollowTheirBudget() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(LAST_VERSION_BEFORE_LINES)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            disableForeignKeys(jdbc);
            Long firstQuarter = insertBudget(jdbc, new SeededBudget("SCHOLARSHIP_INSTALLMENTS", 2026, 1, "100.00"));
            Long thirdQuarter = insertBudget(jdbc, new SeededBudget("SCHOLARSHIP_INSTALLMENTS", 2026, 3, "200.00"));
            insertOffer(jdbc, "SCHOLARSHIP_INSTALLMENTS", thirdQuarter, "APPROVED");
            insertOffer(jdbc, "RETENTION", null, "REQUESTED");

            migrateToLatest(dataSource);

            assertThat(jdbc.queryForObject("select count(*) from discount_budget", Integer.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("select period_start::text from discount_budget", String.class)).isEqualTo("2026-01-01");
            assertThat(jdbc.queryForObject("select period_end::text from discount_budget", String.class)).isEqualTo("2026-12-31");
            assertThat(jdbc.queryForObject("select id from discount_budget", Long.class)).isEqualTo(firstQuarter);
            assertThat(jdbc.queryForObject("select budget_id from discount_offer where category = 'SCHOLARSHIP_INSTALLMENTS'", Long.class))
                    .isEqualTo(firstQuarter);
            assertThat(jdbc.queryForObject("select budget_line from discount_offer where category = 'SCHOLARSHIP_INSTALLMENTS'", String.class))
                    .isEqualTo("SCHOLARSHIPS");
            assertThat(jdbc.queryForObject("select budget_line from discount_offer where category = 'RETENTION'", String.class))
                    .isEqualTo("INDIVIDUAL_OFFERS");
        }
    }

    @Test
    void budgetsOfOneLineAndYearInDifferentCurrenciesAbortTheMigration() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(LAST_VERSION_BEFORE_LINES)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            disableForeignKeys(jdbc);
            insertBudget(jdbc, new SeededBudget("ENROLLMENT_FEE", 2026, 1, "50.00"));
            jdbc.update("insert into discount_budget (category, period_year, period_quarter, period_start, period_end, limit_amount, currency, "
                    + "created_by_person_id, created_at, updated_at) values ('COURSE', 2026, 2, '2026-04-01', '2026-06-30', 70.00, 'USD', 1, now(), now())");

            assertThatThrownBy(() -> migrateToLatest(dataSource)).hasMessageContaining("monedas distintas");
        }
    }

    private static void migrateToLatest(MigrationTestDatabase dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
    }

    private static void disableForeignKeys(JdbcTemplate jdbc) {
        jdbc.execute("alter table discount_budget disable trigger all");
        jdbc.execute("alter table discount_budget_entry disable trigger all");
        jdbc.execute("alter table discount_offer disable trigger all");
    }

    private static Long insertBudget(JdbcTemplate jdbc, SeededBudget budget) {
        int firstMonth = (budget.quarter() - 1) * 3 + 1;
        String start = String.format("%d-%02d-01", budget.year(), firstMonth);
        jdbc.update("insert into discount_budget (category, period_year, period_quarter, period_start, period_end, limit_amount, currency, "
                + "created_by_person_id, created_at, updated_at) values (?, ?, ?, ?::date, (?::date + interval '3 months - 1 day')::date, ?, 'ARS', 1, now(), now())",
                budget.category(), budget.year(), budget.quarter(), start, start, new BigDecimal(budget.limit()));
        return jdbc.queryForObject("select max(id) from discount_budget", Long.class);
    }

    private static void insertEntry(JdbcTemplate jdbc, Long budgetId, String type, BigDecimal amount) {
        jdbc.update("insert into discount_budget_entry (budget_id, type, amount, currency, created_by_person_id, created_at) "
                + "values (?, ?, ?, 'ARS', 1, now())", budgetId, type, amount);
    }

    private static void insertOffer(JdbcTemplate jdbc, String category, Long budgetId, String status) {
        jdbc.update("insert into discount_offer (student_id, category, discount_definition_id, discount_name, program_id, estimated_cost, currency, "
                + "status, budget_id, requested_by_person_id, requested_at, expires_at) "
                + "values (1, ?, 1, 'Oferta sembrada', 1, 10.00, 'ARS', ?, ?, 1, now(), case when cast(? as bigint) is null then null else now() end)",
                category, status, budgetId, budgetId);
    }
}
