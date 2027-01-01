package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestDecider;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.note.service.WaitlistExpiryCreditNoteRequester;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.support.ListenerAtomicityFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.service.CourseWaitlistExpiration;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
class WaitlistExpiryRefundReviewIT extends AbstractIntegrationTest {
    private static final String BANK_TRANSFER_DETAILS = """
            {"type":"BANK_TRANSFER","bankName":"Banco Test","originAccount":"0170099220000067797370","operationNumber":"OP-%d","holderName":"Titular Test","transferDate":"2027-03-01"}
            """;

    @Autowired
    private CourseWaitlistExpiration waitlistExpiration;
    @Autowired
    private AuthorizationRequestDecider decider;
    @Autowired
    private WaitlistExpiryCreditNoteRequester creditNoteRequester;
    @Autowired
    private SystemBillingPersonFinder systemPersonFinder;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private ListenerAtomicityFixtures fixtures;
    private Student student;
    private CourseEnrollment enrollment;

    @BeforeEach
    void aWaitlistedStudent() {
        fixtures = new ListenerAtomicityFixtures(entityManager, jdbc, transactionManager);
        student = fixtures.seedStudent();
        enrollment = fixtures.seedCourseEnrollment(student);
        jdbc.update("update course_enrollment set status = 'WAITLISTED' where id = ?", enrollment.getId());
    }

    @AfterEach
    void restoreBillingFull() {
        SecurityContextHolder.clearContext();
        switchBillingTo("FULL");
    }

    @Test
    @Tag("D-159")
    @Tag("D-165")
    void expiringTheWaitlistOnlyAsksTheDirectorForACreditNote() {
        Invoice admission = paidAdmissionInvoice(BANK_TRANSFER_DETAILS);

        waitlistExpiration.expire(enrollment.getAcademicOfferingCycleId());

        assertThat(enrollmentStatus()).isEqualTo("WAITLIST_EXPIRED");
        assertThat(requestsOn(admission)).containsExactly("ISSUE_CREDIT_NOTE:PENDING");
        assertThat(creditNotesOf(admission)).isZero();
        assertThat(refundsOfStudent()).isZero();
        assertThat(unallocatedCredit()).isEqualByComparingTo("0");
    }

    @Test
    @Tag("D-159")
    @Tag("D-165")
    @Tag("D-533")
    void approvingTheCreditNoteLeavesAPendingRefundOrderAndMovesNoMoney() {
        Invoice admission = paidAdmissionInvoice(BANK_TRANSFER_DETAILS);
        waitlistExpiration.expire(enrollment.getAcademicOfferingCycleId());

        approveThePendingRequestOn(admission);

        assertThat(creditNotesOf(admission)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select reason from credit_note where invoice_id = ?", String.class, admission.getId())).isEqualTo("WAITLIST_EXPIRED");
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(refundsOfStudent()).isEqualTo(1L));
        assertThat(jdbc.queryForList("select status || ':' || requested_by_person_id || ':' || amount from refund where student_current_account_id = ?", String.class,
                accountId())).containsExactly("REQUESTED:" + systemPersonFinder.systemBillingPersonId() + ":30000.00");
        assertThat(requestsOn(admission)).containsExactly("ISSUE_CREDIT_NOTE:APPROVED");
        assertThat(jdbc.queryForList("""
                select a.operation_type || ':' || a.status from authorization_request a join refund r on r.authorization_request_id = a.id
                where r.student_current_account_id = ?
                """, String.class, accountId())).containsExactly("ISSUE_REFUND:PENDING");
        assertThat(jdbc.queryForObject("select count(*) from current_account_entry where entry_type = 'REFUND_PAID' and student_current_account_id = ?", Long.class,
                accountId())).isZero();
        assertThat(jdbc.queryForObject("select refunded_amount from payment where student_current_account_id = ?", BigDecimal.class, accountId()))
                .isEqualByComparingTo("0");
        assertThat(unallocatedCredit()).isEqualByComparingTo("30000");
    }

    @Test
    @Tag("D-159")
    @Tag("D-264")
    void aCashPaymentHasNoRefundDestinationSoTheCreditStaysAsBalanceUntilSomeoneRequestsTheRefund() {
        Invoice admission = paidAdmissionInvoice(null);
        waitlistExpiration.expire(enrollment.getAcademicOfferingCycleId());

        approveThePendingRequestOn(admission);

        assertThat(creditNotesOf(admission)).isEqualTo(1L);
        await().pollDelay(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertThat(refundsOfStudent()).isZero());
        assertThat(unallocatedCredit()).isEqualByComparingTo("30000");
    }

    @Test
    @Tag("D-159")
    void askingTwiceForTheSameEnrollmentKeepsASingleCreditNoteRequest() {
        Invoice admission = paidAdmissionInvoice(BANK_TRANSFER_DETAILS);

        creditNoteRequester.requestCreditNotesOfPaidAdmission(enrollment.getId(), "Curso");
        creditNoteRequester.requestCreditNotesOfPaidAdmission(enrollment.getId(), "Curso");

        assertThat(requestsOn(admission)).containsExactly("ISSUE_CREDIT_NOTE:PENDING");
    }

    @Test
    @Tag("D-165")
    void anUnpaidAdmissionInvoiceDoesNotAskForAnything() {
        Invoice unpaid = BillingTestFixtures.invoice().forStudent(student).forCourseEnrollment(enrollment).ofType(FeeType.ADMINISTRATIVE_FEE).withBaseAmount(ars(30000))
                .pending().build();
        jdbc.update("update invoice set issuing_reason = 'COURSE_ADMISSION' where id = ?", unpaid.getId());

        waitlistExpiration.expire(enrollment.getAcademicOfferingCycleId());

        assertThat(enrollmentStatus()).isEqualTo("WAITLIST_EXPIRED");
        assertThat(requestsOn(unpaid)).isEmpty();
    }

    @Test
    @Tag("D-159")
    void whileBillingIsNotFullTheExpiryDoesNothingInBilling() {
        Invoice admission = paidAdmissionInvoice(BANK_TRANSFER_DETAILS);
        switchBillingTo("MIRROR");

        waitlistExpiration.expire(enrollment.getAcademicOfferingCycleId());

        assertThat(enrollmentStatus()).isEqualTo("WAITLIST_EXPIRED");
        assertThat(requestsOn(admission)).isEmpty();
    }

    private Invoice paidAdmissionInvoice(String bankTransferDetails) {
        Invoice invoice = BillingTestFixtures.invoice().forStudent(student).forCourseEnrollment(enrollment).ofType(FeeType.ADMINISTRATIVE_FEE).withBaseAmount(ars(30000))
                .paid().build();
        jdbc.update("update invoice set issuing_reason = 'COURSE_ADMISSION' where id = ?", invoice.getId());
        if (bankTransferDetails != null) {
            jdbc.update("update payment set method_type = 'BANK_TRANSFER', method_details = cast(? as jsonb) where student_current_account_id = ?",
                    bankTransferDetails.formatted(System.nanoTime()), accountId());
        }
        return invoice;
    }

    private List<String> requestsOn(Invoice invoice) {
        return jdbc.queryForList("""
                select operation_type || ':' || status from authorization_request
                where requested_by_id = ? and (operation_payload ->> 'invoiceId')::bigint = ? order by id
                """, String.class, systemPersonFinder.systemBillingPersonId(), invoice.getId());
    }

    private void approveThePendingRequestOn(Invoice invoice) {
        Long requestId = jdbc.queryForObject("""
                select id from authorization_request
                where status = 'PENDING' and requested_by_id = ? and (operation_payload ->> 'invoiceId')::bigint = ?
                """, Long.class, systemPersonFinder.systemBillingPersonId(), invoice.getId());
        Long directorId = fixtures.seedStudent().getPerson().getId();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(String.valueOf(directorId), null,
                List.of(new SimpleGrantedAuthority("ROLE_DIRECTOR"))));
        decider.approveAndResume(requestId, "Se devuelve lo abonado");
        SecurityContextHolder.clearContext();
    }

    private String enrollmentStatus() {
        return jdbc.queryForObject("select status from course_enrollment where id = ?", String.class, enrollment.getId());
    }

    private Long accountId() {
        return jdbc.queryForObject("select id from student_current_account where student_id = ?", Long.class, student.getId());
    }

    private long creditNotesOf(Invoice invoice) {
        return jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, invoice.getId());
    }

    private long refundsOfStudent() {
        return jdbc.queryForObject("select count(*) from refund where student_current_account_id = ?", Long.class, accountId());
    }

    private BigDecimal unallocatedCredit() {
        return jdbc.queryForObject("select unallocated_credit_amount from student_current_account where id = ?", BigDecimal.class, accountId());
    }

    private void switchBillingTo(String mode) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.executeWithoutResult(status -> jdbc.update("update platform_feature set enabled = true, mode = ? where code = 'BILLING'", mode));
        snapshotHolder.refresh();
    }
}
