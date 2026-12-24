package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("D-571")
class BillingForecastSnapshotControllerIT extends AbstractMonthlyMetricsIT {

    private static final String SNAPSHOTS = "/billing/forecast/snapshots";

    @BeforeEach
    void clearSnapshotsBeforeTheTest() {
        deleteSnapshots();
    }

    @AfterEach
    void clearSnapshotsAfterTheTest() {
        deleteSnapshots();
    }

    private void deleteSnapshots() {
        jdbc.update("delete from billing_forecast_snapshot_line");
        jdbc.update("delete from billing_forecast_snapshot_offer");
        jdbc.update("delete from billing_forecast_snapshot");
    }

    @Test
    void directorSavesASnapshotAndListsItWithTheSavedByNameAndNoDeviation() throws Exception {
        Staff director = newStaff("DIRECTOR");
        String savedBy = jdbc.queryForObject("select name || ' ' || last_name from person where id = ?", String.class, director.personId());
        Long programId = seedProgram(Currency.ARS);

        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + director.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"ARS\",\"programId\":" + programId + ",\"moraPercent\":10,\"dropPercent\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cutoffDate").value(ApplicationTime.today().toString()))
                .andExpect(jsonPath("$.savedBy").value(savedBy))
                .andExpect(jsonPath("$.programId").value(programId))
                .andExpect(jsonPath("$.courseId").doesNotExist())
                .andExpect(jsonPath("$.assumptions.moraPercent").value(10.0))
                .andExpect(jsonPath("$.assumptions.dropPercent").value(5.0))
                .andExpect(jsonPath("$.assumptions.scheduledIncreases").value(true))
                .andExpect(jsonPath("$.total.currency").value("ARS"))
                .andExpect(jsonPath("$.deviation").doesNotExist());

        mockMvc.perform(get(SNAPSHOTS + "?currency=ARS").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].savedBy").value(savedBy))
                .andExpect(jsonPath("$.items[0].programId").value(programId))
                .andExpect(jsonPath("$.items[0].deviation").doesNotExist());
        Integer lines = jdbc.queryForObject("select count(*) from billing_forecast_snapshot_line", Integer.class);
        assertThat(lines).isEqualTo(36);
    }

    @Test
    void administrativeAndSubdirectorSaveWhileTeacherIsForbidden() throws Exception {
        String administrative = newStaff("ADMINISTRATIVO").token();
        String subdirector = newStaff("SUBDIRECTOR").token();
        String teacher = newStaff("DOCENTE").token();
        String administrativeBody = "{\"currency\":\"ARS\",\"programId\":" + seedProgram(Currency.ARS) + "}";
        String subdirectorBody = "{\"currency\":\"ARS\",\"programId\":" + seedProgram(Currency.ARS) + "}";

        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + teacher).contentType(MediaType.APPLICATION_JSON).content(administrativeBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + administrative).contentType(MediaType.APPLICATION_JSON).content(administrativeBody))
                .andExpect(status().isCreated());
        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + subdirector).contentType(MediaType.APPLICATION_JSON).content(subdirectorBody))
                .andExpect(status().isCreated());
        mockMvc.perform(get(SNAPSHOTS + "?currency=ARS").header("Authorization", "Bearer " + teacher)).andExpect(status().isForbidden());
    }

    @Test
    void savingTheSameCurrencyScopeAndCutoffMonthTwiceIsRejectedWithConflict() throws Exception {
        Long programId = seedProgram(Currency.ARS);
        String body = "{\"currency\":\"ARS\",\"programId\":" + programId + "}";

        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FORECAST_SNAPSHOT_ALREADY_SAVED"));
        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"ARS\",\"programId\":" + seedProgram(Currency.ARS) + "}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"USD\",\"programId\":" + seedProgram(Currency.USD) + "}"))
                .andExpect(status().isCreated());
    }

    @Test
    void invalidScopeIsRejectedBeforeSavingAnything() throws Exception {
        mockMvc.perform(post(SNAPSHOTS).header("Authorization", "Bearer " + directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"ARS\",\"programId\":1,\"courseId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FORECAST_REQUEST"));
        Integer saved = jdbc.queryForObject("select count(*) from billing_forecast_snapshot", Integer.class);
        assertThat(saved).isZero();
    }

    @Test
    void deviationComparesWhatWasCollectedWithTheThreeLayersOfTheClosedMonths() throws Exception {
        LocalDate today = ApplicationTime.today();
        YearMonth currentMonth = YearMonth.from(today);
        YearMonth lastMonth = currentMonth.minusMonths(1);
        YearMonth twoMonthsAgo = currentMonth.minusMonths(2);
        Long paid = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today.minusDays(70),
                today.minusDays(40), "PAID", "90.00", "0.00", null);
        Long programId = seedProgramEnrollmentOn(paid, Currency.ARS);
        seedAllocation(arsAccountId, paid, Currency.ARS, "90.00", lastMonth.atDay(10));
        Long snapshotId = seedSnapshot(twoMonthsAgo, programId);
        seedSnapshotLine(snapshotId, "PAID", twoMonthsAgo, "20.00");
        seedSnapshotLine(snapshotId, "ISSUED", twoMonthsAgo, "10.00");
        seedSnapshotLine(snapshotId, "PROJECTED", twoMonthsAgo, "10.00");
        seedSnapshotLine(snapshotId, "PAID", lastMonth, "60.00");
        seedSnapshotLine(snapshotId, "ISSUED", lastMonth, "30.00");
        seedSnapshotLine(snapshotId, "PROJECTED", lastMonth, "10.00");
        seedSnapshotLine(snapshotId, "PAID", currentMonth, "500.00");
        seedSnapshotLine(snapshotId, "PROJECTED", currentMonth, "500.00");

        mockMvc.perform(get(SNAPSHOTS + "?currency=ARS").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(snapshotId))
                .andExpect(jsonPath("$.items[0].deviation.closedMonths").value(2))
                .andExpect(jsonPath("$.items[0].deviation.expected.amount").value("140.00"))
                .andExpect(jsonPath("$.items[0].deviation.collected.amount").value("90.00"))
                .andExpect(jsonPath("$.items[0].deviation.difference.amount").value("-50.00"))
                .andExpect(jsonPath("$.items[0].deviation.difference.currency").value("ARS"));
    }

    @Test
    void snapshotWithoutClosedMonthsHasNoDeviation() throws Exception {
        YearMonth currentMonth = YearMonth.from(ApplicationTime.today());
        Long snapshotId = seedSnapshot(currentMonth, null);
        seedSnapshotLine(snapshotId, "PROJECTED", currentMonth, "100.00");
        seedSnapshotLine(snapshotId, "PROJECTED", currentMonth.plusMonths(1), "100.00");

        mockMvc.perform(get(SNAPSHOTS + "?currency=ARS").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].deviation").doesNotExist());
    }

    @Test
    void listingIsPagedNewestFirstAndFilteredByCurrency() throws Exception {
        YearMonth currentMonth = YearMonth.from(ApplicationTime.today());
        Long older = seedSnapshot(currentMonth.minusMonths(3), null);
        Long newer = seedSnapshot(currentMonth.minusMonths(1), null);
        jdbc.update("update billing_forecast_snapshot set saved_at = timestamp '2020-01-01 10:00:00' where id = ?", older);
        jdbc.update("update billing_forecast_snapshot set saved_at = timestamp '2020-02-01 10:00:00' where id = ?", newer);
        Long dollars = seedSnapshot(currentMonth, null);
        jdbc.update("update billing_forecast_snapshot set currency = 'USD' where id = ?", dollars);

        mockMvc.perform(get(SNAPSHOTS + "?currency=ARS&page=0&size=1").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(newer));
        mockMvc.perform(get(SNAPSHOTS + "?currency=ARS&page=1&size=1").header("Authorization", "Bearer " + directorToken))
                .andExpect(jsonPath("$.items[0].id").value(older));
    }

    private Long seedSnapshot(YearMonth fromMonth, Long programId) {
        Long personId = jdbc.queryForObject("select min(id) from person", Long.class);
        return jdbc.queryForObject("insert into billing_forecast_snapshot (currency, cutoff_date, from_month, months, program_id, mora_percent, drop_percent, "
                        + "scheduled_increases, total, saved_by_id, saved_at) values ('ARS', ?, ?, 12, ?, 0, 0, true, 1000.00, ?, now()) returning id",
                Long.class, fromMonth.atDay(5), fromMonth.atDay(1), programId, personId);
    }

    private void seedSnapshotLine(Long snapshotId, String layer, YearMonth month, String amount) {
        jdbc.update("insert into billing_forecast_snapshot_line (snapshot_id, layer, month, amount) values (?, ?, ?, cast(? as numeric))",
                snapshotId, layer, month.atDay(1), amount);
    }
}
