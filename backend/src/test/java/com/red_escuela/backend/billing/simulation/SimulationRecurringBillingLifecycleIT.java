package com.red_escuela.backend.billing.simulation;

import com.red_escuela.backend.billing.payment.domain.PaymentMethodType;
import com.red_escuela.backend.billing.payment.domain.RefundRequestResult;
import com.red_escuela.backend.billing.payment.dto.CompleteRefundRequest;
import com.red_escuela.backend.billing.payment.dto.RequestRefundRequest;
import com.red_escuela.backend.billing.payment.usecase.CompleteRefundUseCase;
import com.red_escuela.backend.billing.payment.usecase.RequestRefundUseCase;
import com.red_escuela.backend.billing.run.service.MonthlyRunDraftReviewer;
import com.red_escuela.backend.enrollment.dto.WithdrawEnrollmentRequest;
import com.red_escuela.backend.enrollment.usecase.StaffEnrollmentChange;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryDispatchJob;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestDecider;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.support.ListenerAtomicityFixtures;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.service.CourseWaitlistExpiration;
import com.red_escuela.backend.identity.entity.Student;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.time.Duration;

import static com.red_escuela.backend.billing.simulation.Ledger.Row;
import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SimulationTest
class SimulationRecurringBillingLifecycleIT extends AbstractSimulationTest {

    private static final YearMonth MARCH = YearMonth.of(2027, 3);
    private static final YearMonth APRIL = YearMonth.of(2027, 4);
    private static final YearMonth MAY = YearMonth.of(2027, 5);
    private static final YearMonth JUNE = YearMonth.of(2027, 6);
    private static final StatusChangeActor REVIEWER = new StatusChangeActor(null, "simulation-reviewer");

    @Autowired
    private MonthlyRunDraftReviewer draftReviewer;
    @Autowired
    private StaffEnrollmentChange staffEnrollmentChange;
    @Autowired
    private RequestRefundUseCase requestRefund;
    @Autowired
    private CompleteRefundUseCase completeRefund;
    @Autowired
    private EmailDeliveryDispatchJob emailDispatch;
    @Autowired
    private CourseWaitlistExpiration waitlistExpiration;
    @Autowired
    private AuthorizationRequestDecider authorizationDecider;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private static LocalDate day(int month, int dayOfMonth) {
        return LocalDate.of(2027, month, dayOfMonth);
    }

    private static Row enrollmentFee(String outstanding, String paymentStatus) {
        return Row.of("ENROLLMENT_FEE", MARCH, day(3, 1), day(3, 1), "60000.00", outstanding, "ISSUED", paymentStatus);
    }

    private static Row installment(YearMonth month, LocalDate issued, LocalDate due, String outstanding, String paymentStatus) {
        return Row.of("MONTHLY_INSTALLMENT", month, issued, due, "48000.00", outstanding, "ISSUED", paymentStatus);
    }

    private static Row lateFee(LocalDate issued, LocalDate due, String total, String outstanding, String paymentStatus) {
        return Row.of("LATE_FEE", APRIL, issued, due, total, outstanding, "ISSUED", paymentStatus);
    }

    private Map<String, Object> standing(Scenario scenario) {
        return jdbcTemplate.queryForMap("select status, suspended_since from enrollment_payment_standing where student_id = ?", scenario.studentId());
    }

    private BigDecimal credit(Scenario scenario) {
        return jdbcTemplate.queryForObject("select unallocated_credit_amount from student_current_account where student_id = ?", BigDecimal.class, scenario.studentId());
    }

    private List<String> reminderDeliveries(Scenario scenario) {
        return jdbcTemplate.queryForList("""
                select channel || ':' || status from notification_delivery
                where recipient_person_id = (select person_id from student where id = ?) and dedup_key like 'collection-reminder:%'
                """, String.class, scenario.studentId());
    }

    private void switchIssuanceToReviewFrom(Scenario scenario, LocalDate effectiveFrom) {
        jdbcTemplate.update("""
                insert into configuration_version (scope, topic_key, config_values, status, effective_from, change_reason, proposed_by_id, proposed_at, decided_by_id, decided_at,
                                                   direct_publication)
                values ('ISSUANCE', 'ISSUANCE', '{"type":"ISSUANCE","issuanceMode":"REVIEW","continueIssuingWhileOverdue":true,"maxRetryAttempts":5,"retryBackoffHours":[1,3,6,12,24]}'::jsonb,
                        'EFFECTIVE', ?, 'Simulation review mode', ?, now(), ?, now(), true)
                """, java.sql.Date.valueOf(effectiveFrom), scenario.directorId(), scenario.directorId());
    }

    @Test
    @Tag("D-052")
    @Tag("D-455")
    @Tag("D-517")
    @Tag("D-139")
    @Tag("D-241")
    @Tag("D-066")
    @Tag("D-330")
    @Tag("D-159")
    @Tag("D-403")
    void oneStudentChainsIssuanceReminderPartialPaymentLateFeeSuspensionReviewWithdrawalAndRefund() {
        Scenario scenario = scenario(Timeline.Mode.SPARSE, 0, 1);

        scenario.enrollStudent(day(3, 1));
        jdbcTemplate.update("update person set email_verified = true where id = (select person_id from student where id = ?)", scenario.studentId());
        scenario.ledger().hasExactly(enrollmentFee("60000.00", "PENDING"), installment(MARCH, day(3, 1), day(3, 11), "48000.00", "PENDING"));

        scenario.advanceTo(day(3, 5)).payEverythingDue();
        scenario.advanceTo(day(4, 5));
        scenario.ledger().hasExactly(enrollmentFee("0.00", "PAID"), installment(MARCH, day(3, 1), day(3, 11), "0.00", "PAID"),
                installment(APRIL, day(4, 1), day(4, 12), "48000.00", "PENDING"));

        scenario.payAmount("20000.00");
        assertThat(credit(scenario)).isEqualByComparingTo("20000.00");
        scenario.ledger().hasExactly(enrollmentFee("0.00", "PAID"), installment(MARCH, day(3, 1), day(3, 11), "0.00", "PAID"),
                installment(APRIL, day(4, 1), day(4, 12), "48000.00", "PENDING"));

        scenario.advanceTo(day(4, 6));
        assertThat(reminderDeliveries(scenario)).containsExactlyInAnyOrder("IN_APP:SENT", "IN_APP:SENT", "EMAIL:QUEUED");
        assertThat(emailDispatch.dispatchDueEmails()).isEqualTo(1);
        assertThat(reminderDeliveries(scenario)).containsExactlyInAnyOrder("IN_APP:SENT", "IN_APP:SENT", "EMAIL:SENT_SIMULATED");
        assertThat(jdbcTemplate.queryForObject("""
                select count(*) from notification_delivery where channel = 'WHATSAPP_API' and recipient_person_id = (select person_id from student where id = ?)
                """, Long.class, scenario.studentId())).isZero();

        scenario.advanceTo(day(4, 30));
        assertThat(scenario.ledger().rows().get(2).paymentStatus()).isEqualTo("OVERDUE");

        scenario.advanceTo(day(5, 1));
        assertThat(standing(scenario)).containsEntry("status", "SUSPENDED").containsEntry("suspended_since", java.sql.Date.valueOf(day(5, 1)));
        scenario.ledger().hasExactly(enrollmentFee("0.00", "PAID"), installment(MARCH, day(3, 1), day(3, 11), "0.00", "PAID"),
                installment(APRIL, day(4, 1), day(4, 12), "48000.00", "OVERDUE"), lateFee(day(5, 1), day(5, 11), "1468.80", "1468.80", "PENDING"));

        scenario.advanceTo(day(5, 3)).payEverythingDue();
        assertThat(standing(scenario)).containsEntry("status", "UP_TO_DATE");
        scenario.advanceTo(day(5, 10)).payEverythingDue();
        assertThat(credit(scenario)).isEqualByComparingTo("19755.20");
        scenario.ledger().hasExactly(enrollmentFee("0.00", "PAID"), installment(MARCH, day(3, 1), day(3, 11), "0.00", "PAID"),
                installment(APRIL, day(4, 1), day(4, 12), "0.00", "PAID"), lateFee(day(5, 1), day(5, 11), "1468.80", "0.00", "PAID"),
                lateFee(day(5, 3), day(5, 13), "244.80", "0.00", "PAID"), installment(MAY, day(5, 3), day(5, 13), "0.00", "PAID"));

        switchIssuanceToReviewFrom(scenario, day(6, 1));
        scenario.advanceTo(day(6, 1));
        List<Long> drafts = jdbcTemplate.queryForList("""
                select i.id from invoice i join student_current_account a on a.id = i.student_current_account_id
                where a.student_id = ? and i.document_status = 'DRAFT' order by i.id
                """, Long.class, scenario.studentId());
        assertThat(drafts).hasSize(1);
        assertThat(scenario.ledger().rows()).last().isEqualTo(Row.of("MONTHLY_INSTALLMENT", JUNE, null, null, "48000.00", "48000.00", "DRAFT", null));
        assertThat(scenario.ledger().outstandingTotal()).isEqualByComparingTo("0");

        Long runId = jdbcTemplate.queryForObject("select monthly_invoice_run_id from invoice where id = ?", Long.class, drafts.get(0));
        scenario.advanceTo(day(6, 3));
        draftReviewer.approveDraftsOfRun(runId, drafts, UUID.randomUUID().toString(), REVIEWER);
        assertThat(scenario.ledger().rows()).last().isEqualTo(Row.of("MONTHLY_INSTALLMENT", JUNE, day(6, 3), day(6, 14), "48000.00", "48000.00", "ISSUED", "PENDING"));
        scenario.payEverythingDue();
        assertThat(scenario.ledger().outstandingTotal()).isEqualByComparingTo("0");

        scenario.advanceTo(day(6, 20));
        scenario.asDirector(() -> staffEnrollmentChange.withdrawProgram(scenario.enrollmentId(), new WithdrawEnrollmentRequest(day(6, 20), "Baja pedida por la familia")));
        assertThat(jdbcTemplate.queryForObject("select status from program_enrollment where id = ?", String.class, scenario.enrollmentId())).isEqualTo("WITHDRAWN");

        scenario.advanceTo(day(8, 5));
        assertThat(scenario.ledger().rows()).hasSize(7);
        assertThat(scenario.ledger().outstandingTotal()).isEqualByComparingTo("0");
        assertThat(credit(scenario)).isEqualByComparingTo("19755.20");

        BigDecimal refundable = credit(scenario);
        scenario.asDirector(() -> {
            RefundRequestResult result = requestRefund.requestRefundOnBehalfOfStudent(scenario.studentId(),
                    new RequestRefundRequest(ars(refundable), "alias.simulado", "Titular Simulado"), UUID.randomUUID().toString());
            assertThat(result.parts()).hasSize(1);
            completeRefund.completeRefund(result.parts().get(0).getId(), new CompleteRefundRequest(day(8, 5), "REF-SIM-1", PaymentMethodType.CASH));
        });
        assertThat(credit(scenario)).isEqualByComparingTo("0.00");
        assertThat(jdbcTemplate.queryForObject("""
                select count(*) from current_account_entry where entry_type = 'REFUND_PAID'
                  and student_current_account_id = (select id from student_current_account where student_id = ?)
                """, Long.class, scenario.studentId())).isEqualTo(1L);

        scenario.finish();
    }

    @Test
    @Tag("D-159")
    @Tag("D-165")
    @Tag("D-533")
    @Tag("D-353")
    void waitlistExpiryAfterLateFeesLeavesAReviewRefundOrderWithoutMovingMoneyAndRemindersStayInAppAndEmail() {
        Scenario scenario = scenario(Timeline.Mode.SPARSE, 0, 1);
        scenario.enrollStudent(day(3, 1));
        jdbcTemplate.update("update person set email_verified = true where id = (select person_id from student where id = ?)", scenario.studentId());
        scenario.advanceTo(day(3, 5)).payEverythingDue();
        scenario.advanceTo(day(5, 1));
        assertThat(standing(scenario)).containsEntry("status", "SUSPENDED");
        scenario.advanceTo(day(5, 3)).payEverythingDue();
        scenario.advanceTo(day(5, 10)).payEverythingDue();
        assertThat(scenario.ledger().outstandingTotal()).isEqualByComparingTo("0");
        BigDecimal creditBefore = credit(scenario);

        ListenerAtomicityFixtures courseFixtures = new ListenerAtomicityFixtures(entityManager, jdbcTemplate, transactionManager);
        Student student = entityManager.find(Student.class, scenario.studentId());
        CourseEnrollment courseEnrollment = courseFixtures.seedCourseEnrollment(student);
        jdbcTemplate.update("update course_enrollment set status = 'WAITLISTED' where id = ?", courseEnrollment.getId());
        Invoice admission = BillingTestFixtures.invoice().forStudent(student).forCourseEnrollment(courseEnrollment).ofType(FeeType.ADMINISTRATIVE_FEE)
                .withBaseAmount(ars(30000)).paid().build();
        jdbcTemplate.update("update invoice set issuing_reason = 'COURSE_ADMISSION' where id = ?", admission.getId());
        jdbcTemplate.update("""
                update payment set method_type = 'BANK_TRANSFER', paid_on = date '2027-05-10', method_details = cast(? as jsonb)
                where id = (select max(p.id) from payment p join student_current_account a on a.id = p.student_current_account_id where a.student_id = ?)
                """, """
                {"type":"BANK_TRANSFER","bankName":"Banco Test","originAccount":"0170099220000067797370","operationNumber":"OP-SIM-1","holderName":"Titular Test","transferDate":"2027-05-10"}
                """, scenario.studentId());

        waitlistExpiration.expire(courseEnrollment.getAcademicOfferingCycleId());

        Long requestId = jdbcTemplate.queryForObject("""
                select id from authorization_request where status = 'PENDING' and (operation_payload ->> 'invoiceId')::bigint = ?
                """, Long.class, admission.getId());
        scenario.asDirector(() -> authorizationDecider.approveAndResume(requestId, "Se devuelve lo abonado"));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(jdbcTemplate.queryForObject("""
                select count(*) from refund where student_current_account_id = (select id from student_current_account where student_id = ?) and status = 'REQUESTED'
                """, Long.class, scenario.studentId())).isEqualTo(1L));
        assertThat(jdbcTemplate.queryForObject("""
                select count(*) from current_account_entry where entry_type = 'REFUND_PAID'
                  and student_current_account_id = (select id from student_current_account where student_id = ?)
                """, Long.class, scenario.studentId())).isZero();
        assertThat(credit(scenario)).isGreaterThanOrEqualTo(creditBefore);

        int remindersBefore = reminderDeliveries(scenario).size();
        scenario.advanceTo(day(6, 16));
        List<String> reminders = reminderDeliveries(scenario);
        assertThat(reminders.size()).isGreaterThan(remindersBefore);
        assertThat(reminders).anyMatch(delivery -> delivery.startsWith("IN_APP:")).anyMatch(delivery -> delivery.startsWith("EMAIL:"));
        assertThat(jdbcTemplate.queryForObject("""
                select count(*) from notification_delivery where channel = 'WHATSAPP_API' and recipient_person_id = (select person_id from student where id = ?)
                """, Long.class, scenario.studentId())).isZero();

        scenario.finish();
    }
}
