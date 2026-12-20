package com.red_escuela.backend.billing.note.service;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static com.red_escuela.backend.billing.account.domain.AccountTestData.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MonthlyRunCancellationIT extends AbstractInvoiceCancellationIT {
    private static final AtomicInteger NEXT_PERIOD = new AtomicInteger();
    private static final String REASON = "Corrida emitida con el precio equivocado";

    private record Fixture(Long runId, Long unpaid, Long secondUnpaid, Long paid, Long withCreditNote, Long cancelled, Long withGateway, Long underReview) {

        List<Long> all() {
            return List.of(unpaid, secondUnpaid, paid, withCreditNote, cancelled, withGateway, underReview);
        }

        List<Long> untouched() {
            return List.of(paid, withCreditNote, cancelled, withGateway, underReview);
        }
    }

    private Fixture runWithEveryKindOfInstallment() {
        Staff director = newStaff("DIRECTOR");
        Long unpaid = unpaidInvoice("1000.00").invoiceId();
        Long secondUnpaid = unpaidInvoice("2000.00").invoiceId();
        Scenario paidScenario = unpaidInvoice("3000.00");
        payAccount(paidScenario.accountId(), "3000.00", LocalDate.of(2027, 3, 1));
        Scenario creditNoteScenario = unpaidInvoice("5000.00");
        try {
            requestCreditNote(creditNoteScenario.invoiceId(), director, creditNoteBody("BILLING_ERROR", "Ajuste parcial por error", 1, "500.00"), 201);
            Scenario cancelledScenario = unpaidInvoice("6000.00");
            requestCancellation(cancelledScenario.invoiceId(), director, cancellationBody("CANCELLATION", "Ya anulada antes de la corrida"), 201);
            Long gateway = unpaidInvoice("7000.00").invoiceId();
            BillingTestFixtures.persistMercadoPagoCheckout(gateway, ars("7000.00").value());
            Long underReview = unpaidInvoice("8000.00").invoiceId();
            jdbc.update("update invoice set payment_status = 'PAYMENT_UNDER_REVIEW' where id = ?", underReview);
            Fixture fixture = new Fixture(insertRun("REAL"), unpaid, secondUnpaid, paidScenario.invoiceId(), creditNoteScenario.invoiceId(),
                    cancelledScenario.invoiceId(), gateway, underReview);
            attachInvoicesToRun(fixture.runId(), fixture.all());
            return fixture;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private Long insertRun(String mode) {
        LocalDate period = LocalDate.of(2040, 1, 1).plusMonths(NEXT_PERIOD.getAndIncrement());
        return jdbc.queryForObject("""
                insert into monthly_invoice_run (period, mode, issuance_mode, business_date, pricing_date, status, trigger, started_at, finished_at)
                values (?, ?, 'DIRECT', ?, ?, 'COMPLETED', 'SCHEDULED', ?, ?) returning id
                """, Long.class, period, mode, period, period, period.atTime(4, 0), period.atTime(4, 30));
    }

    private void attachInvoicesToRun(Long runId, List<Long> invoiceIds) {
        jdbc.update("insert into monthly_invoice_run_item (monthly_invoice_run_id, enrollment_type, enrollment_id, result, invoice_ids) values (?, 'PROGRAM', ?, 'ISSUED', cast(? as bigint[]))",
                runId, System.nanoTime() % 1_000_000, "{" + invoiceIds.stream().map(String::valueOf).collect(Collectors.joining(",")) + "}");
    }

    private MvcResult preview(Long runId, Staff staff, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/monthly-invoice-runs/" + runId + "/cancellation-previews").header("Authorization", "Bearer " + staff.token()))
                .andExpect(status().is(expectedStatus)).andReturn();
    }

    private MvcResult execute(Long runId, Long previewId, String reason, boolean confirmed, Staff staff, int expectedStatus) throws Exception {
        String body = "{\"previewId\":" + previewId + ",\"reason\":\"" + reason + "\",\"confirmed\":" + confirmed + "}";
        return mockMvc.perform(post("/monthly-invoice-runs/" + runId + "/cancellations").header("Authorization", "Bearer " + staff.token())
                .contentType(APPLICATION_JSON).content(body)).andExpect(status().is(expectedStatus)).andReturn();
    }

    private Long previewIdOf(MvcResult result) throws Exception {
        return Long.valueOf(JsonPath.read(result.getResponse().getContentAsString(), "$.previewId").toString());
    }

    private List<Integer> valuesAt(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private String codeOf(MvcResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.code");
    }

    private String skipReasonOf(MvcResult result, Long invoiceId) throws Exception {
        List<String> reasons = JsonPath.read(result.getResponse().getContentAsString(), "$.skipped[?(@.invoiceId == " + invoiceId + ")].skipReason");
        return reasons.get(0);
    }

    private long creditNotesOf(List<Long> invoiceIds) {
        return invoiceIds.stream().mapToLong(this::creditNoteCountOf).sum();
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    @Test
    void previewSeparatesCancellableInvoicesFromTheOnesLeftUntouched() throws Exception {
        Fixture fixture = runWithEveryKindOfInstallment();

        MvcResult result = preview(fixture.runId(), newStaff("DIRECTOR"), 201);

        assertThat(valuesAt(result, "$.cancellable[*].invoiceId")).containsExactlyInAnyOrder(fixture.unpaid().intValue(), fixture.secondUnpaid().intValue());
        assertThat(valuesAt(result, "$.skipped[*].invoiceId")).hasSize(5);
        assertThat(skipReasonOf(result, fixture.paid())).isEqualTo("PAID");
        assertThat(skipReasonOf(result, fixture.withCreditNote())).isEqualTo("WITH_CREDIT_NOTE");
        assertThat(skipReasonOf(result, fixture.cancelled())).isEqualTo("ALREADY_CANCELLED");
        assertThat(skipReasonOf(result, fixture.withGateway())).isEqualTo("GATEWAY_COLLECTION");
        assertThat(skipReasonOf(result, fixture.underReview())).isEqualTo("UNDER_REVIEW");
        assertThat(paymentStatusOf(fixture.unpaid())).isEqualTo("PENDING");
        assertThat(creditNotesOf(List.of(fixture.unpaid(), fixture.secondUnpaid()))).isZero();
    }

    @Test
    void executionCancelsOnlyThePreviewedInvoicesAndLeavesPaymentsCreditNotesAndGatewayUntouched() throws Exception {
        Fixture fixture = runWithEveryKindOfInstallment();
        Staff director = newStaff("DIRECTOR");
        Long previewId = previewIdOf(preview(fixture.runId(), director, 201));
        long paymentsBefore = count("payment");
        long checkoutsBefore = count("gateway_checkout");
        long untouchedCreditNotesBefore = creditNotesOf(fixture.untouched());
        String paidStatus = paymentStatusOf(fixture.paid());
        String creditNoteOutstanding = outstandingOf(fixture.withCreditNote());

        MvcResult result = execute(fixture.runId(), previewId, REASON, true, director, 200);

        assertThat(JsonPath.<Integer>read(result.getResponse().getContentAsString(), "$.cancelledCount")).isEqualTo(2);
        assertThat(JsonPath.<Boolean>read(result.getResponse().getContentAsString(), "$.replayed")).isFalse();
        assertThat(paymentStatusOf(fixture.unpaid())).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(fixture.secondUnpaid())).isEqualTo("CANCELLED");
        assertThat(creditNoteCountOf(fixture.unpaid())).isEqualTo(1);
        assertThat(creditNoteCountOf(fixture.secondUnpaid())).isEqualTo(1);
        assertThat(paymentStatusOf(fixture.paid())).isEqualTo(paidStatus);
        assertThat(outstandingOf(fixture.withCreditNote())).isEqualTo(creditNoteOutstanding);
        assertThat(paymentStatusOf(fixture.withGateway())).isEqualTo("PENDING");
        assertThat(paymentStatusOf(fixture.underReview())).isEqualTo("PAYMENT_UNDER_REVIEW");
        assertThat(count("payment")).isEqualTo(paymentsBefore);
        assertThat(count("gateway_checkout")).isEqualTo(checkoutsBefore);
        assertThat(creditNotesOf(fixture.untouched())).isEqualTo(untouchedCreditNotesBefore);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'MONTHLY_RUN_INVOICES_CANCELLED' and entity_type = 'MONTHLY_INVOICE_RUN' and entity_id = ?",
                Long.class, fixture.runId())).isEqualTo(1);
    }

    @Test
    void secondExecutionReturnsTheStoredResultWithoutCancellingAgain() throws Exception {
        Fixture fixture = runWithEveryKindOfInstallment();
        Staff director = newStaff("DIRECTOR");
        Long previewId = previewIdOf(preview(fixture.runId(), director, 201));
        execute(fixture.runId(), previewId, REASON, true, director, 200);
        long creditNotesAfterFirst = creditNoteCount();
        long auditAfterFirst = count("audit_log");

        MvcResult second = execute(fixture.runId(), previewId, REASON, true, director, 200);

        assertThat(JsonPath.<Boolean>read(second.getResponse().getContentAsString(), "$.replayed")).isTrue();
        assertThat(JsonPath.<Integer>read(second.getResponse().getContentAsString(), "$.cancelledCount")).isEqualTo(2);
        assertThat(creditNoteCount()).isEqualTo(creditNotesAfterFirst);
        assertThat(count("audit_log")).isEqualTo(auditAfterFirst);
    }

    @Test
    void executionIsRejectedWhenAnInvoiceChangedAfterThePreview() throws Exception {
        Fixture fixture = runWithEveryKindOfInstallment();
        Staff director = newStaff("DIRECTOR");
        Long previewId = previewIdOf(preview(fixture.runId(), director, 201));
        Long accountId = jdbc.queryForObject("select student_current_account_id from invoice where id = ?", Long.class, fixture.unpaid());
        payAccount(accountId, "1000.00", LocalDate.of(2027, 3, 2));

        MvcResult result = execute(fixture.runId(), previewId, REASON, true, director, 409);

        assertThat(codeOf(result)).isEqualTo("MONTHLY_RUN_CANCELLATION_PREVIEW_STALE");
        assertThat(paymentStatusOf(fixture.secondUnpaid())).isEqualTo("PENDING");
        assertThat(creditNoteCountOf(fixture.secondUnpaid())).isZero();
    }

    @Test
    void expiredPreviewIsRejected() throws Exception {
        MutableClock.INSTANCE.setDate(LocalDate.of(2027, 3, 1));
        Fixture fixture = runWithEveryKindOfInstallment();
        Staff director = newStaff("DIRECTOR");
        Long previewId = previewIdOf(preview(fixture.runId(), director, 201));
        MutableClock.INSTANCE.advance(Duration.ofMinutes(16));

        MvcResult result = execute(fixture.runId(), previewId, REASON, true, director, 409);

        assertThat(codeOf(result)).isEqualTo("MONTHLY_RUN_CANCELLATION_PREVIEW_EXPIRED");
        assertThat(paymentStatusOf(fixture.unpaid())).isEqualTo("PENDING");
    }

    @Test
    void gatewayCheckoutThatAlreadyExpiredDoesNotBlockTheCancellation() throws Exception {
        MutableClock.INSTANCE.setDate(LocalDate.of(2027, 3, 1));
        Fixture fixture = runWithEveryKindOfInstallment();
        jdbc.update("update gateway_checkout set expires_at = created_at + interval '1 minute' where invoice_id = ?", fixture.withGateway());
        MutableClock.INSTANCE.advance(Duration.ofMinutes(5));

        MvcResult result = preview(fixture.runId(), newStaff("DIRECTOR"), 201);

        assertThat(valuesAt(result, "$.cancellable[*].invoiceId")).contains(fixture.withGateway().intValue());
    }

    @Test
    void onlyTheDirectorCanPreviewAndExecute() throws Exception {
        Fixture fixture = runWithEveryKindOfInstallment();
        Long previewId = previewIdOf(preview(fixture.runId(), newStaff("DIRECTOR"), 201));

        for (String role : List.of("SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR")) {
            Staff other = newStaff(role);
            preview(fixture.runId(), other, 403);
            execute(fixture.runId(), previewId, REASON, true, other, 403);
        }

        assertThat(paymentStatusOf(fixture.unpaid())).isEqualTo("PENDING");
    }

    @Test
    void reasonShorterThanTenCharactersAndMissingConfirmationAreRejected() throws Exception {
        Fixture fixture = runWithEveryKindOfInstallment();
        Staff director = newStaff("DIRECTOR");
        Long previewId = previewIdOf(preview(fixture.runId(), director, 201));

        execute(fixture.runId(), previewId, "corto", true, director, 400);
        MvcResult notConfirmed = execute(fixture.runId(), previewId, REASON, false, director, 400);

        assertThat(codeOf(notConfirmed)).isEqualTo("MONTHLY_RUN_CANCELLATION_NOT_CONFIRMED");
        assertThat(paymentStatusOf(fixture.unpaid())).isEqualTo("PENDING");
    }

    @Test
    void simulationRunsCannotBeCancelledAndAnUnknownPreviewIsNotFound() throws Exception {
        Staff director = newStaff("DIRECTOR");
        Long simulation = insertRun("SIMULATION");
        Fixture fixture = runWithEveryKindOfInstallment();

        MvcResult result = preview(simulation, director, 409);
        execute(fixture.runId(), 999_999L, REASON, true, director, 404);

        assertThat(codeOf(result)).isEqualTo("MONTHLY_RUN_CANCELLATION_NOT_ALLOWED");
    }
}
