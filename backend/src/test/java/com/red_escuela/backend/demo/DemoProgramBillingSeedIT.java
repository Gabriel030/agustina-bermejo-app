package com.red_escuela.backend.demo;

import com.red_escuela.backend.billing.run.service.MonthlyInvoiceRunExecutor;
import com.red_escuela.backend.testsupport.MonthlyInvoiceRunTestDriver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DemoProgramBillingSeedIT extends AbstractFullDemoSeedIT {

    private static final String ACTIVE = "i.document_status <> 'DISCARDED'";

    @Autowired
    private MonthlyInvoiceRunExecutor monthlyInvoiceRunExecutor;
    @Autowired
    private DemoClock demoClock;
    @Autowired
    private Clock clock;

    private long count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Long.class, args);
    }

    private BigDecimal sum(String sql, Object... args) {
        BigDecimal total = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
        return total == null ? BigDecimal.ZERO : total;
    }

    private long lines(String username, String feeType, String paymentStatus) {
        return count("""
                select count(*) from invoice_line l join invoice i on i.id = l.invoice_id join program_enrollment pe on pe.id = l.program_enrollment_id
                join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = ? and l.fee_type = ? and i.payment_status = ? and %s""".formatted(ACTIVE), username, feeType, paymentStatus);
    }

    private long allLines(String username, String feeType) {
        return count("""
                select count(*) from invoice_line l join invoice i on i.id = l.invoice_id join program_enrollment pe on pe.id = l.program_enrollment_id
                join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = ? and l.fee_type = ? and %s""".formatted(ACTIVE), username, feeType);
    }

    private BigDecimal discounts(String username, String discountType) {
        return sum("""
                select sum(d.discount_amount) from invoice_discount d join invoice_line l on l.id = d.invoice_line_id join invoice i on i.id = l.invoice_id
                join program_enrollment pe on pe.id = l.program_enrollment_id join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = ? and d.discount_type = ? and %s""".formatted(ACTIVE), username, discountType);
    }

    private long discountedLines(String username, String discountType) {
        return count("""
                select count(*) from invoice_discount d join invoice_line l on l.id = d.invoice_line_id join invoice i on i.id = l.invoice_id
                join program_enrollment pe on pe.id = l.program_enrollment_id join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = ? and d.discount_type = ? and %s""".formatted(ACTIVE), username, discountType);
    }

    private String enrollmentStatus(String username, int cohortOrdinal) {
        return jdbcTemplate.queryForObject("""
                select pe.status from program_enrollment pe join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = ? order by pe.id limit 1 offset ?""", String.class, username, cohortOrdinal);
    }

    private long invoiceCount() {
        return count("select count(*) from invoice");
    }

    private long lineCount() {
        return count("select count(*) from invoice_line");
    }

    private long receiptCount() {
        return count("select count(*) from bank_transfer_receipt");
    }

    private long programEnrollmentCount() {
        return count("select count(*) from program_enrollment");
    }

    @Test
    void noEnrollmentHasTwoActiveLinesForTheSamePeriodAndConcept() {
        List<Map<String, Object>> duplicates = jdbcTemplate.queryForList("""
                select l.program_enrollment_id, l.period, l.fee_type, count(*) c from invoice_line l join invoice i on i.id = l.invoice_id
                where %s and l.program_enrollment_id is not null and l.fee_type <> 'LATE_FEE' group by 1,2,3 having count(*) > 1""".formatted(ACTIVE));
        assertThat(duplicates).isEmpty();
        assertThat(count("select count(*) from (select period from monthly_invoice_run where mode = 'REAL' and status <> 'FAILED' group by period having count(*) > 1) x"))
                .isZero();
    }

    @Test
    void activeStudentsHaveExactlyOneInstallmentPerMonthOfBothLectiveYears() {
        assertThat(allLines("martin.olivera", "MONTHLY_INSTALLMENT")).isEqualTo(20);
        assertThat(lines("martin.olivera", "MONTHLY_INSTALLMENT", "PAID")).isEqualTo(20);
        assertThat(allLines("martin.olivera", "ENROLLMENT_FEE")).isEqualTo(2);
        assertThat(lines("martin.olivera", "ENROLLMENT_FEE", "PAID")).isEqualTo(2);
        assertThat(allLines("paula.nunez", "MONTHLY_INSTALLMENT")).isEqualTo(20);
    }

    @Test
    void blockedAndEnabledStudentsOweOverdueInstallmentsAndAreBlockedExceptTheOneWithException() {
        for (String username : List.of("romina.cabral", "gonzalo.ferrari")) {
            assertThat(lines(username, "MONTHLY_INSTALLMENT", "OVERDUE")).isGreaterThanOrEqualTo(5);
            assertThat(lines(username, "MONTHLY_INSTALLMENT", "PAID")).isGreaterThanOrEqualTo(10);
        }
        assertThat(count("""
                select count(*) from debt_block_exception e join student s on s.id = e.student_id join person p on p.id = s.person_id where p.username = 'gonzalo.ferrari'"""))
                .isGreaterThanOrEqualTo(1);
        assertThat(count("""
                select count(*) from debt_block_exception e join student s on s.id = e.student_id join person p on p.id = s.person_id where p.username = 'romina.cabral'"""))
                .isZero();
    }

    @Test
    void discountsMatchThePolicy() {
        assertThat(discountedLines("paula.nunez", "SCHOLARSHIP")).isEqualTo(20);
        assertThat(discounts("paula.nunez", "SCHOLARSHIP")).isEqualByComparingTo("432000");
        assertThat(discountedLines("martin.olivera", "SCHOLARSHIP")).isZero();
        assertThat(discountedLines("dario.quiroga", "COHORT_PROMOTION")).isEqualTo(4);
        assertThat(discountedLines("noelia.paz", "COHORT_PROMOTION")).isEqualTo(4);
        assertThat(discounts("noelia.paz", "COHORT_PROMOTION")).isEqualByComparingTo("32400");
        assertThat(discountedLines("camila.rios", "COHORT_PROMOTION")).isZero();
        assertThat(discounts("tamara.molina", "COHORT_ENTRY")).isEqualByComparingTo("55000");
        assertThat(discountedLines("martin.olivera", "COHORT_ENTRY")).isZero();
    }

    @Test
    void enrollmentFeeIsPaidUnpaidOrExempt() {
        assertThat(lines("martin.olivera", "ENROLLMENT_FEE", "PAID")).isEqualTo(2);
        assertThat(lines("dario.quiroga", "ENROLLMENT_FEE", "OVERDUE")).isEqualTo(1);
        assertThat(sum("""
                select sum(i.outstanding_amount) from invoice_line l join invoice i on i.id = l.invoice_id join program_enrollment pe on pe.id = l.program_enrollment_id
                join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = 'noelia.paz' and l.fee_type = 'ENROLLMENT_FEE' and """ + " " + ACTIVE)).isEqualByComparingTo("0");
        assertThat(allLines("noelia.paz", "ENROLLMENT_FEE")).isLessThanOrEqualTo(1);
        assertThat(count("""
                select count(*) from enrollment_fee_exemption e join program_enrollment pe on pe.id = e.program_enrollment_id join student s on s.id = pe.student_id
                join person p on p.id = s.person_id where p.username = 'noelia.paz'""")).isEqualTo(1);
    }

    @Test
    void receiptsAreApprovedRejectedAndPending() {
        assertThat(count("select count(*) from bank_transfer_receipt r where r.status = 'REJECTED' and exists (select 1 from invoice_line l where l.invoice_id = r.invoice_id and l.program_enrollment_id is not null)")).isEqualTo(1);
        assertThat(count("select count(*) from bank_transfer_receipt r where r.status = 'PENDING_REVIEW' and exists (select 1 from invoice_line l where l.invoice_id = r.invoice_id and l.program_enrollment_id is not null)")).isEqualTo(1);
        assertThat(count("select count(*) from bank_transfer_receipt where status = 'APPROVED'")).isGreaterThanOrEqualTo(10);
        assertThat(lines("lisandro.vera", "MONTHLY_INSTALLMENT", "PAYMENT_UNDER_REVIEW")).isEqualTo(1);
    }

    @Test
    void overpaymentLeavesCreditBalance() {
        assertThat(sum("""
                select a.unallocated_credit_amount from student_current_account a join student s on s.id = a.student_id join person p on p.id = s.person_id
                where p.username = 'julieta.ibarra'""")).isEqualByComparingTo("58000");
    }

    @Test
    void withdrawnStudentsHaveNoFutureInstallmentsAndCohortChangerHasTwoEnrollments() {
        assertThat(enrollmentStatus("ivan.sosa", 0)).isEqualTo("WITHDRAWN");
        assertThat(allLines("ivan.sosa", "MONTHLY_INSTALLMENT")).isLessThanOrEqualTo(14);
        assertThat(count("""
                select count(*) from invoice_line l join invoice i on i.id = l.invoice_id join program_enrollment pe on pe.id = l.program_enrollment_id
                join student s on s.id = pe.student_id join person p on p.id = s.person_id
                where p.username = 'ivan.sosa' and l.period > date '2026-06-30' and %s""".formatted(ACTIVE))).isZero();
        assertThat(enrollmentStatus("esteban.rojas", 0)).isEqualTo("WITHDRAWN");
        assertThat(enrollmentStatus("esteban.rojas", 1)).isEqualTo("ENROLLED");
    }

    @Test
    void collectionNoticesWereGeneratedForOverdueAndUpcomingInvoices() {
        assertThat(count("select count(*) from notification_delivery where kind like '%AFTER_DUE_REMINDER'")).isPositive();
        assertThat(count("select count(*) from notification_delivery where kind like '%BEFORE_DUE_REMINDER'")).isPositive();
    }

    @Test
    void seedingAgainAndRunningTheMonthlyJobTwiceCreateNothingNew() {
        long invoices = invoiceCount();
        long lines = lineCount();
        long receipts = receiptCount();
        long enrollments = programEnrollmentCount();

        seedAgain();

        assertThat(invoiceCount()).isEqualTo(invoices);
        assertThat(lineCount()).isEqualTo(lines);
        assertThat(receiptCount()).isEqualTo(receipts);
        assertThat(programEnrollmentCount()).isEqualTo(enrollments);

        demoClock.travelTo(LocalDate.of(2026, 12, 10));
        try {
            MonthlyInvoiceRunTestDriver driver = new MonthlyInvoiceRunTestDriver(monthlyInvoiceRunExecutor, jdbcTemplate, clock);
            driver.runWithoutForgettingPreviousRuns(YearMonth.of(2026, 12));
            driver.runWithoutForgettingPreviousRuns(YearMonth.of(2026, 12));
        } finally {
            demoClock.backToPresent();
        }

        assertThat(invoiceCount()).isEqualTo(invoices);
        assertThat(lineCount()).isEqualTo(lines);
    }
}
