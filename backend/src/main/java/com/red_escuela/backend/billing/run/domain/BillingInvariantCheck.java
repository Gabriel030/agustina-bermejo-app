package com.red_escuela.backend.billing.run.domain;

import java.util.List;

public enum BillingInvariantCheck {
    INVOICE_ALLOCATED_IN_PART_OR_BEYOND_ITS_TOTAL("I-03", "I-03 invoice allocated in part or beyond its total", """
            select 'invoice ' || i.id
            from invoice i
            where @INVOICES@ and i.document_status = 'ISSUED' and %1$s not in (0, i.total - i.credited_amount)
            """.formatted(Fragments.NET_ALLOCATED_OF_INVOICE)),
    PAID_INVOICE_WITHOUT_COVERAGE("I-04", "I-04 paid invoice not covered by allocations or credit notes", """
            select 'invoice ' || i.id
            from invoice i
            where @INVOICES@ and i.payment_status = 'PAID' and i.total > 0
              and %1$s + i.credited_amount <> i.total
            """.formatted(Fragments.NET_ALLOCATED_OF_INVOICE)),
    TOTAL_DIFFERS_FROM_OUTSTANDING_ALLOCATIONS_AND_CREDIT_NOTES("I-09", "I-09 total differs from outstanding plus allocations plus credit notes", """
            select 'invoice ' || i.id
            from invoice i
            where @INVOICES@ and i.document_status = 'ISSUED'
              and i.total <> i.outstanding_amount + %1$s + i.credited_amount
            """.formatted(Fragments.NET_ALLOCATED_OF_INVOICE)),
    LATE_FEE_DAY_COVERED_BY_TWO_DEBIT_NOTES("I-11a", "I-11a a day of an origin is covered by two debit notes", """
            select 'origin ' || a.origin_invoice_id || ' periods ' || a.period_start || ' and ' || b.period_start
            from late_fee_charge a join late_fee_charge b on b.origin_invoice_id = a.origin_invoice_id and b.id > a.id
            where daterange(a.period_start, a.period_end, '[]') && daterange(b.period_start, b.period_end, '[]')
              and a.reinstates_correction_id is null and b.reinstates_correction_id is null
            """),
    LATE_FEE_PERIOD_CROSSES_MONTHS_OR_STARTS_BEFORE_DUE_DATE("I-11b", "I-11b a period crosses months or starts on or before the due date of its origin", """
            select 'debit note ' || c.debit_note_id
            from late_fee_charge c join invoice o on o.id = c.origin_invoice_id
            where date_trunc('month', c.period_start) <> date_trunc('month', c.period_end) or c.period_start <= o.due_date
            """),
    LATE_FEE_OVER_DEBIT_NOTE_OR_NON_ACCRUING_CHARGE("I-11d", "I-11d late fee over a debit note or over a charge that does not accrue", """
            select 'debit note ' || c.debit_note_id || ' origin ' || c.origin_invoice_id
            from late_fee_charge c join invoice o on o.id = c.origin_invoice_id
            where o.document_type <> 'INVOICE' or o.invoice_type not in ('MONTHLY_INSTALLMENT', 'ENROLLMENT_FEE')
            """),
    LATE_FEE_AMOUNT_DIFFERS_FROM_ITS_FORMULA("I-11f", "I-11f the amount differs from base times daily rate times charged days rounded half up", """
            select 'debit note ' || c.debit_note_id
            from late_fee_charge c join invoice d on d.id = c.debit_note_id
            where d.total <> round(c.base_amount * c.daily_rate * c.charged_days, 2)
            """),
    LATE_FEE_ISSUED_WHILE_ORIGIN_UNDER_PAYMENT_REVIEW("I-11g", "I-11g late fee issued while the origin is under payment review", """
            select 'debit note ' || c.debit_note_id
            from late_fee_charge c join invoice o on o.id = c.origin_invoice_id
            where o.payment_status = 'PAYMENT_UNDER_REVIEW' and c.created_at >= (
                select max(sc.occurred_at) from invoice_status_change sc
                where sc.invoice_id = o.id and sc.status_kind = 'PAYMENT' and sc.to_status = 'PAYMENT_UNDER_REVIEW')
            """),
    LATE_FEE_DEBIT_NOTE_LIVE_OVER_CANCELLED_INSTALLMENT("I-21-late-fee", "I-21 late fee debit note with balance left over a cancelled installment", """
            select 'debit note ' || c.debit_note_id
            from late_fee_charge c
            join invoice o on o.id = c.origin_invoice_id
            join invoice d on d.id = c.debit_note_id
            where o.payment_status = 'CANCELLED' and d.payment_status <> 'CANCELLED'
              and exists (select 1 from invoice_line l where l.invoice_id = d.id
                          and (l.amount - l.discount_amount) - l.credited_amount - l.free_credited_amount > 0)
            """),
    DOCUMENT_HISTORY_DOES_NOT_END_IN_CURRENT_STATUS("I-17-document", "I-17 document history does not end in the current document status", """
            select 'invoice ' || i.id
            from invoice i
            where @INVOICES@ and coalesce((select c.to_status from invoice_status_change c
                    where c.invoice_id = i.id and c.status_kind = 'DOCUMENT' order by c.id desc limit 1), '') <> i.document_status
            """),
    PAYMENT_HISTORY_DOES_NOT_END_IN_CURRENT_STATUS("I-17-payment", "I-17 payment history does not end in the current payment status", """
            select 'invoice ' || i.id
            from invoice i
            where @INVOICES@ and coalesce((select c.to_status from invoice_status_change c
                    where c.invoice_id = i.id and c.status_kind = 'PAYMENT' order by c.id desc limit 1), '')
                  <> coalesce(i.payment_status, '')
            """),
    INVOICE_WITHOUT_ITS_INITIAL_HISTORY_ROW("I-17-initial", "I-17 invoice without its initial history row", """
            select 'invoice ' || i.id
            from invoice i
            where @INVOICES@ and not exists (select 1 from invoice_status_change c
                    where c.invoice_id = i.id and c.status_kind = 'DOCUMENT' and c.from_status is null and c.to_status = 'DRAFT')
            """),
    EVENT_PUBLICATION_PENDING_FOR_TOO_LONG("I-18", "I-18 event publication pending for more than one hour", """
            select 'publication ' || id || ' ' || event_type
            from event_publication
            where completion_date is null and publication_date < now() - interval '1 hour'
            order by publication_date
            """);

    private final String metricCode;
    private final String invariant;
    private final String sql;

    BillingInvariantCheck(String metricCode, String invariant, String sql) {
        this.metricCode = metricCode;
        this.invariant = invariant;
        this.sql = sql;
    }

    public String metricCode() {
        return metricCode;
    }

    public String invariant() {
        return invariant;
    }

    public String sql() {
        return sql;
    }

    public static List<BillingInvariantCheck> inPriorityOrder() {
        return List.of(values());
    }

    private static final class Fragments {
        static final String NET_ALLOCATED_OF_INVOICE = """
                (select coalesce(sum(case when a.reverses_allocation_id is null then a.amount else -a.amount end), 0)
                 from payment_allocation a where a.invoice_id = i.id)""";

        private Fragments() {
        }
    }
}
