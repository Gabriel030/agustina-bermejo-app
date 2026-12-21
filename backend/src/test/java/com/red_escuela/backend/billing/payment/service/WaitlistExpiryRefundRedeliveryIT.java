package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestDecider;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.events.CreditNoteIssuedEvent;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.support.ListenerAtomicityFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.service.CourseWaitlistExpiration;
import com.red_escuela.backend.identity.entity.Student;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Map;
import java.time.Duration;
import java.util.List;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class WaitlistExpiryRefundRedeliveryIT extends AbstractIntegrationTest {
    private static final String BANK_TRANSFER_DETAILS = """
            {"type":"BANK_TRANSFER","bankName":"Banco Test","originAccount":"0170099220000067797370","operationNumber":"OP-%d","holderName":"Titular Test","transferDate":"2027-03-01"}
            """;

    @Autowired
    private CourseWaitlistExpiration waitlistExpiration;
    @Autowired
    private AuthorizationRequestDecider decider;
    @Autowired
    private WaitlistExpiryRefundListener listener;
    @MockitoSpyBean
    private WaitlistExpiryRefundRequester requester;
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
    void aWaitlistedStudentWithAPaidAdmission() {
        fixtures = new ListenerAtomicityFixtures(entityManager, jdbc, transactionManager);
        student = fixtures.seedStudent();
        enrollment = fixtures.seedCourseEnrollment(student);
        jdbc.update("update course_enrollment set status = 'WAITLISTED' where id = ?", enrollment.getId());
    }

    @AfterEach
    void clean() {
        SecurityContextHolder.clearContext();
        reset(requester);
    }

    @Test
    @Tag("D-159")
    void theSameCreditNoteEventDeliveredTwiceKeepsASingleRefundOrder() {
        Invoice admission = issueCreditNoteOfPaidAdmission();
        awaitSingleRefundOrder();
        CreditNoteIssuedEvent event = eventOf(admission);

        deliver(event);
        deliver(event);

        assertThat(refundOrders()).isEqualTo(1L);
        assertThat(refundRequests()).isEqualTo(1L);
        assertThat(processedClaims(event)).isEqualTo(1L);
        assertThat(creditNotesOf(admission)).isEqualTo(1L);
    }

    @Test
    @Tag("D-159")
    void aRedeliveryWithAnotherEventIdOfTheSameCreditNoteDoesNotDuplicateTheRefundOrderBecauseOfTheIdempotencyKey() {
        Invoice admission = issueCreditNoteOfPaidAdmission();
        awaitSingleRefundOrder();

        deliver(eventOf(admission));

        assertThat(refundOrders()).isEqualTo(1L);
        assertThat(refundRequests()).isEqualTo(1L);
        assertThat(creditNotesOf(admission)).isEqualTo(1L);
    }

    @Test
    @Tag("D-159")
    void aCutAfterTheRefundOrderWasRequestedRollsBackTheOrderAndTheClaimTogetherAndTheRedeliveryConverges() {
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("cut after the refund order");
        }).when(requester).requestRefundOf(any());
        Invoice admission = paidAdmissionInvoice();
        waitlistExpiration.expire(enrollment.getCourse().getId());
        approveThePendingRequestOn(admission);
        verify(requester, timeout(30000).atLeastOnce()).requestRefundOf(any());
        CreditNoteIssuedEvent event = eventOf(admission);

        assertThat(creditNotesOf(admission)).isEqualTo(1L);
        assertThat(refundOrders()).isZero();
        assertThat(refundRequests()).isZero();
        assertThat(processedClaims(event)).isZero();

        doCallRealMethod().when(requester).requestRefundOf(any());
        deliver(event);
        deliver(event);

        assertThat(refundOrders()).isEqualTo(1L);
        assertThat(refundRequests()).isEqualTo(1L);
        assertThat(processedClaims(event)).isEqualTo(1L);
        assertThat(creditNotesOf(admission)).isEqualTo(1L);
    }

    private void deliver(CreditNoteIssuedEvent event) {
        AopTestUtils.<WaitlistExpiryRefundListener>getUltimateTargetObject(listener).requestRefundOfWaitlistCreditNote(event);
    }

    private Invoice issueCreditNoteOfPaidAdmission() {
        Invoice admission = paidAdmissionInvoice();
        waitlistExpiration.expire(enrollment.getCourse().getId());
        approveThePendingRequestOn(admission);
        return admission;
    }

    private void awaitSingleRefundOrder() {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(refundOrders()).isEqualTo(1L));
    }

    private CreditNoteIssuedEvent eventOf(Invoice invoice) {
        Map<String, Object> note = jdbc.queryForMap("select id, credit_note_number, invoice_number, total_amount, currency, issue_date from credit_note where invoice_id = ?",
                invoice.getId());
        return CreditNoteIssuedEvent.issuedFor((Long) note.get("id"), (String) note.get("credit_note_number"), invoice.getId(), (String) note.get("invoice_number"),
                student.getPerson().getId(), null, "WAITLIST_EXPIRED", (java.math.BigDecimal) note.get("total_amount"), (String) note.get("currency"),
                ((java.sql.Date) note.get("issue_date")).toLocalDate());
    }

    private Invoice paidAdmissionInvoice() {
        Invoice invoice = BillingTestFixtures.invoice().forStudent(student).forCourseEnrollment(enrollment).ofType(FeeType.ADMINISTRATIVE_FEE).withBaseAmount(ars(30000))
                .paid().build();
        jdbc.update("update invoice set issuing_reason = 'COURSE_ADMISSION' where id = ?", invoice.getId());
        jdbc.update("update payment set method_type = 'BANK_TRANSFER', method_details = cast(? as jsonb) where student_current_account_id = ?",
                BANK_TRANSFER_DETAILS.formatted(System.nanoTime()), accountId());
        return invoice;
    }

    private void approveThePendingRequestOn(Invoice invoice) {
        Long requestId = jdbc.queryForObject("""
                select id from authorization_request
                where status = 'PENDING' and operation_type = 'ISSUE_CREDIT_NOTE' and (operation_payload ->> 'invoiceId')::bigint = ?
                """, Long.class, invoice.getId());
        Long directorId = fixtures.seedStudent().getPerson().getId();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(String.valueOf(directorId), null,
                List.of(new SimpleGrantedAuthority("ROLE_DIRECTOR"))));
        decider.approveAndResume(requestId, "Se devuelve lo abonado");
        SecurityContextHolder.clearContext();
    }

    private Long accountId() {
        return jdbc.queryForObject("select id from student_current_account where student_id = ?", Long.class, student.getId());
    }

    private long creditNotesOf(Invoice invoice) {
        return jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, invoice.getId());
    }

    private long refundOrders() {
        return jdbc.queryForObject("select count(*) from refund where student_current_account_id = ?", Long.class, accountId());
    }

    private long refundRequests() {
        return jdbc.queryForObject("""
                select count(*) from authorization_request a join refund r on r.authorization_request_id = a.id
                where r.student_current_account_id = ? and a.operation_type = 'ISSUE_REFUND'
                """, Long.class, accountId());
    }

    private long processedClaims(CreditNoteIssuedEvent event) {
        return jdbc.queryForObject("select count(*) from processed_effect where event_id = ? and handler_name = ?", Long.class, event.eventId(),
                WaitlistExpiryRefundListener.HANDLER);
    }
}
