package com.red_escuela.backend.billing.run.operation;

import com.red_escuela.backend.billing.account.service.AbstractCurrentAccountIT;
import com.red_escuela.backend.billing.run.domain.BillingInvariantCheck;
import com.red_escuela.backend.billing.run.domain.BillingInvariantViolations;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-076")
@Tag("D-091")
class BillingInvariantReconcilerIT extends AbstractCurrentAccountIT {
    private static final LocalDate DUE = LocalDate.of(2027, 3, 10);
    private static final List<String> WATCHED_TABLES = List.of("invoice", "invoice_line", "invoice_status_change", "payment_allocation", "current_account_entry",
            "student_current_account", "late_fee_charge", "event_publication");

    @Autowired
    private BillingInvariantScanner scanner;
    @Autowired
    private BillingInvariantReconciler reconciler;
    @Autowired
    private MeterRegistry meterRegistry;

    private List<String> detailsOf(BillingInvariantCheck check) {
        return scanner.scan(check).details();
    }

    private Long newInvoice() {
        Long account = newAccountId(newStudentId(), com.red_escuela.backend.shared.domain.Currency.ARS);
        return issueAdministrativeFeeWithLedgerDebit(account, "50000.00", DUE);
    }

    private Long accountOf(Long invoiceId) {
        return jdbc.queryForObject("select student_current_account_id from invoice where id = ?", Long.class, invoiceId);
    }

    private void withoutTriggers(Runnable work) {
        transactionTemplate.executeWithoutResult(status -> {
            jdbc.execute("set local session_replication_role = replica");
            work.run();
        });
    }

    private void allocate(Long invoiceId, String amount) {
        withoutTriggers(() -> jdbc.update("insert into payment_allocation (student_current_account_id, invoice_id, amount, amount_currency, effective_date, allocated_on, recorded_at, actor_process) "
                + "values (?, ?, ?::numeric, 'ARS', ?, ?, now(), 'TEST')", accountOf(invoiceId), invoiceId, amount, DUE, DUE));
    }

    private Long insertLateFeeCharge(Long originInvoiceId, Long debitNoteId, LocalDate periodStart, LocalDate periodEnd, int chargedDays) {
        withoutTriggers(() -> jdbc.update("insert into late_fee_charge (debit_note_id, origin_invoice_id, student_current_account_id, fact_date, late_payment_version_id, "
                        + "base_amount, currency, created_at, period_start, period_end, daily_rate, charged_days, cutoff_kind) "
                        + "values (?, ?, ?, ?, 999999, 50000, 'ARS', now(), ?, ?, 0.001, ?, 'MONTH_CLOSE')",
                debitNoteId, originInvoiceId, accountOf(originInvoiceId), periodEnd, periodStart, periodEnd, chargedDays));
        return jdbc.queryForObject("select max(id) from late_fee_charge where debit_note_id = ?", Long.class, debitNoteId);
    }

    @Test
    void anInvoiceAllocatedBeyondItsTotalIsDetectedAsI03() {
        Long invoice = newInvoice();
        allocate(invoice, "60000.00");

        assertThat(detailsOf(BillingInvariantCheck.INVOICE_ALLOCATED_IN_PART_OR_BEYOND_ITS_TOTAL)).contains("invoice " + invoice);
    }

    @Test
    void aPaidInvoiceWithoutAllocationsOrCreditNotesIsDetectedAsI04() {
        Long invoice = newInvoice();
        jdbc.update("update invoice set payment_status = 'PAID', paid_amount = total, outstanding_amount = 0 where id = ?", invoice);

        assertThat(detailsOf(BillingInvariantCheck.PAID_INVOICE_WITHOUT_COVERAGE)).contains("invoice " + invoice);
    }

    @Test
    void anInvoiceWhoseOutstandingAmountDisappearedWithoutADocumentIsDetectedAsI09() {
        Long invoice = newInvoice();
        jdbc.update("update invoice set payment_status = 'PAID', paid_amount = total, outstanding_amount = 0 where id = ?", invoice);

        assertThat(detailsOf(BillingInvariantCheck.TOTAL_DIFFERS_FROM_OUTSTANDING_ALLOCATIONS_AND_CREDIT_NOTES)).contains("invoice " + invoice);
    }

    @Test
    void twoDebitNotesCoveringTheSameDayAreDetectedAsI11a() {
        Long origin = newInvoice();
        Long firstNote = newInvoice();
        Long secondNote = newInvoice();
        jdbc.execute("alter table late_fee_charge drop constraint ex_late_fee_charge_no_overlapping_days");
        try {
            insertLateFeeCharge(origin, firstNote, DUE.plusDays(1), DUE.plusDays(10), 10);
            insertLateFeeCharge(origin, secondNote, DUE.plusDays(2), DUE.plusDays(9), 8);

            assertThat(detailsOf(BillingInvariantCheck.LATE_FEE_DAY_COVERED_BY_TWO_DEBIT_NOTES)).anyMatch(detail -> detail.startsWith("origin " + origin + " periods "));
        } finally {
            jdbc.update("delete from late_fee_charge where origin_invoice_id = ?", origin);
            jdbc.execute("alter table late_fee_charge add constraint ex_late_fee_charge_no_overlapping_days "
                    + "exclude using gist (origin_invoice_id with =, daterange(period_start, period_end, '[]') with &&) where (reinstates_correction_id is null)");
        }
    }

    @Test
    void aLateFeePeriodStartingOnTheDueDateIsDetectedAsI11b() {
        Long origin = newInvoice();
        Long note = newInvoice();
        insertLateFeeCharge(origin, note, DUE, DUE.plusDays(3), 4);

        assertThat(detailsOf(BillingInvariantCheck.LATE_FEE_PERIOD_CROSSES_MONTHS_OR_STARTS_BEFORE_DUE_DATE)).contains("debit note " + note);
    }

    @Test
    void aLateFeeOverAnOriginThatDoesNotAccrueIsDetectedAsI11d() {
        Long origin = newInvoice();
        Long note = newInvoice();
        insertLateFeeCharge(origin, note, DUE.plusDays(1), DUE.plusDays(3), 3);
        jdbc.update("update invoice set invoice_type = 'ADMINISTRATIVE_FEE' where id = ?", origin);

        assertThat(detailsOf(BillingInvariantCheck.LATE_FEE_OVER_DEBIT_NOTE_OR_NON_ACCRUING_CHARGE)).contains("debit note " + note + " origin " + origin);
    }

    @Test
    void aLateFeeAmountThatDiffersFromItsFormulaIsDetectedAsI11f() {
        Long origin = newInvoice();
        Long note = newInvoice();
        insertLateFeeCharge(origin, note, DUE.plusDays(1), DUE.plusDays(3), 3);

        assertThat(detailsOf(BillingInvariantCheck.LATE_FEE_AMOUNT_DIFFERS_FROM_ITS_FORMULA)).contains("debit note " + note);
    }

    @Test
    void aLateFeeIssuedWhileTheOriginWasUnderPaymentReviewIsDetectedAsI11g() {
        Long origin = newInvoice();
        Long note = newInvoice();
        jdbc.update("update invoice set payment_status = 'PAYMENT_UNDER_REVIEW' where id = ?", origin);
        withoutTriggers(() -> jdbc.update("insert into invoice_status_change (invoice_id, status_kind, from_status, to_status, event, actor_process, occurred_at) "
                + "values (?, 'PAYMENT', 'PENDING', 'PAYMENT_UNDER_REVIEW', 'TEST', 'TEST', now() - interval '1 hour')", origin));
        insertLateFeeCharge(origin, note, DUE.plusDays(1), DUE.plusDays(3), 3);

        assertThat(detailsOf(BillingInvariantCheck.LATE_FEE_ISSUED_WHILE_ORIGIN_UNDER_PAYMENT_REVIEW)).contains("debit note " + note);
    }

    @Test
    void aLiveLateFeeDebitNoteOverACancelledInstallmentIsDetectedAsI21() {
        Long origin = newInvoice();
        Long note = newInvoice();
        insertLateFeeCharge(origin, note, DUE.plusDays(1), DUE.plusDays(3), 3);
        jdbc.update("update invoice set payment_status = 'CANCELLED', outstanding_amount = 0, credited_amount = total where id = ?", origin);

        assertThat(detailsOf(BillingInvariantCheck.LATE_FEE_DEBIT_NOTE_LIVE_OVER_CANCELLED_INSTALLMENT)).contains("debit note " + note);
    }

    @Test
    void anInvoiceWhoseHistoryDoesNotEndInItsCurrentStatusOrLacksItsInitialRowIsDetectedAsI17() {
        Long mismatched = newInvoice();
        Long withoutInitial = newInvoice();
        Long documentMismatch = newInvoice();
        withoutTriggers(() -> {
            jdbc.update("update invoice set payment_status = 'OVERDUE' where id = ?", mismatched);
            jdbc.update("delete from invoice_status_change where invoice_id = ? and from_status is null", withoutInitial);
            jdbc.update("delete from invoice_status_change where invoice_id = ? and status_kind = 'DOCUMENT' and to_status = 'ISSUED'", documentMismatch);
        });

        assertThat(detailsOf(BillingInvariantCheck.DOCUMENT_HISTORY_DOES_NOT_END_IN_CURRENT_STATUS)).contains("invoice " + documentMismatch);
        assertThat(detailsOf(BillingInvariantCheck.PAYMENT_HISTORY_DOES_NOT_END_IN_CURRENT_STATUS)).contains("invoice " + mismatched);
        assertThat(detailsOf(BillingInvariantCheck.INVOICE_WITHOUT_ITS_INITIAL_HISTORY_ROW)).contains("invoice " + withoutInitial);
    }

    @Test
    void anEventPublicationPendingForMoreThanAnHourIsDetectedAsI18AndARecentOneIsNot() {
        UUID stale = UUID.randomUUID();
        UUID recent = UUID.randomUUID();
        jdbc.update("insert into event_publication (id, listener_id, event_type, serialized_event, publication_date) values (?, 'l', 'StaleEvent', '{}', now() - interval '2 hours')", stale);
        jdbc.update("insert into event_publication (id, listener_id, event_type, serialized_event, publication_date) values (?, 'l', 'RecentEvent', '{}', now())", recent);

        List<String> details = detailsOf(BillingInvariantCheck.EVENT_PUBLICATION_PENDING_FOR_TOO_LONG);

        assertThat(details).contains("publication " + stale + " StaleEvent").doesNotContain("publication " + recent + " RecentEvent");
    }

    @Test
    void reconcilingPublishesTheViolationsOfEveryInvariantAsAGaugeAndDoesNotModifyAnyData() {
        Long invoice = newInvoice();
        jdbc.update("update invoice set payment_status = 'PAID', paid_amount = total, outstanding_amount = 0 where id = ?", invoice);
        allocate(invoice, "60000.00");
        List<String> before = WATCHED_TABLES.stream().map(this::fingerprintOf).toList();

        reconciler.reconcile();

        assertThat(meterRegistry.get(BillingInvariantReconciler.VIOLATIONS_METER).tag("invariant", "I-09").gauge().value()).isGreaterThanOrEqualTo(1.0);
        assertThat(meterRegistry.get(BillingInvariantReconciler.VIOLATIONS_METER).tag("invariant", "I-03").gauge().value()).isGreaterThanOrEqualTo(1.0);
        assertThat(WATCHED_TABLES.stream().map(this::fingerprintOf).toList()).isEqualTo(before);
    }

    @Test
    void everyCheckHasADistinctMetricCodeAndRunsWithoutErrorsOnTheRealSchema() {
        assertThat(BillingInvariantCheck.inPriorityOrder()).extracting(BillingInvariantCheck::metricCode).doesNotHaveDuplicates();
        BillingInvariantCheck.inPriorityOrder().forEach(check -> {
            BillingInvariantViolations violations = scanner.scan(check);
            assertThat(violations.check()).isEqualTo(check);
        });
    }

    private String fingerprintOf(String table) {
        return jdbc.queryForObject("select coalesce(md5(string_agg(t::text, ',' order by t::text)), '') || ':' || count(*) from " + table + " t", String.class);
    }
}
