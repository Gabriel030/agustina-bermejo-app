package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.billing.collections.domain.EnrollmentClosedWhileSuspendedEvent;
import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import com.red_escuela.backend.billing.collections.domain.SuspendedEnrollmentClosureReport;
import com.red_escuela.backend.billing.collections.service.EnrollmentPaymentStandingOnEnrollmentClosedListener;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.billing.service.SuspendedEnrollmentClosureService;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.module.ProgramEnrollmentNonpaymentWithdrawalPort;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import static com.red_escuela.backend.billing.account.domain.AccountTestData.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

@Tag("D-142")
@Tag("D-147")
@Tag("D-296")
class SuspendedProgramEnrollmentClosureRedeliveryIT extends AbstractInvoiceCancellationIT {
    private static final int YEAR = 2027;
    private static final LocalDate CLOSING_DAY = LocalDate.of(YEAR + 1, 1, 5);

    @Autowired
    private SuspendedEnrollmentClosureService closureService;
    @Autowired
    private EnrollmentPaymentStandingOnEnrollmentClosedListener closedListener;
    @Autowired
    private ProgramRepository programRepository;
    @Autowired
    private ProgramEnrollmentRepository programEnrollmentRepository;
    @MockitoSpyBean
    private ProgramEnrollmentNonpaymentWithdrawalPort withdrawalPort;

    @AfterEach
    void resetSpy() {
        reset(withdrawalPort);
    }

    private record Suspended(Long studentId, Long enrollmentId, Invoice may, Invoice june) {
    }

    private Suspended suspendedEnrollmentWithAnEndedCycle() {
        Long studentId = newStudentId();
        Student student = studentRepository.findById(studentId).orElseThrow();
        Program program = new Program();
        program.setName("Carrera suspendida " + System.nanoTime());
        program.setTotalYears(3);
        program.setTotalCreditsRequired(0);
        Program savedProgram = programRepository.save(program);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(savedProgram);
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.of(YEAR, 3, 1, 10, 0));
        ProgramEnrollment saved = programEnrollmentRepository.save(enrollment);
        Long templateId = templateStartingOn(savedProgram, LocalDate.of(YEAR, 3, 1));
        inTransaction(() -> {
            TestTemplateTerms.publish(entityManager, entityManager.find(ProgramYearBillingTemplate.class, templateId));
            return null;
        });
        jdbc.update("insert into enrollment_payment_standing (program_enrollment_id, student_id, status, suspended_since, last_closed_month) values (?, ?, 'SUSPENDED', ?, ?)",
                saved.getId(), studentId, java.sql.Date.valueOf(LocalDate.of(YEAR, 4, 1)), java.sql.Date.valueOf(LocalDate.of(YEAR, 4, 1)));
        return new Suspended(studentId, saved.getId(), issue(saved, 5), issue(saved, 6));
    }

    private Invoice issue(ProgramEnrollment enrollment, int month) {
        return BillingTestFixtures.invoice().forProgramEnrollment(enrollment).ofType(FeeType.MONTHLY_INSTALLMENT).forPeriod(YearMonth.of(YEAR, month))
                .dueOn(LocalDate.of(YEAR, month, 10)).withBaseAmount(ars("80000.00").value()).build();
    }

    private SuspendedEnrollmentClosureReport closeOn(LocalDate businessDate) {
        MutableClock.INSTANCE.setDate(businessDate);
        SuspendedEnrollmentClosureReport report = closureService.closeFinishedCyclesReportingFailures();
        awaitEventsDrained();
        return report;
    }

    private void awaitEventsDrained() {
        await().atMost(Duration.ofSeconds(25)).until(() -> jdbc.queryForObject("select count(*) from event_publication where completion_date is null", Long.class) == 0L);
    }

    private String enrollmentStatus(Suspended suspended) {
        return jdbc.queryForObject("select status from program_enrollment where id = ?", String.class, suspended.enrollmentId());
    }

    private String standingStatus(Suspended suspended) {
        return jdbc.queryForObject("select status from enrollment_payment_standing where program_enrollment_id = ?", String.class, suspended.enrollmentId());
    }

    private long standingChanges(Suspended suspended) {
        return jdbc.queryForObject("select count(*) from enrollment_payment_status_change c join enrollment_payment_standing s on s.id = c.standing_id "
                + "where s.program_enrollment_id = ?", Long.class, suspended.enrollmentId());
    }

    private long creditNotes(Suspended suspended) {
        return jdbc.queryForObject("select count(*) from credit_note where invoice_id in (?, ?)", Long.class, suspended.may().getId(), suspended.june().getId());
    }

    private long accountEntries(Suspended suspended) {
        return jdbc.queryForObject("select count(*) from current_account_entry e join invoice i on i.student_current_account_id = e.student_current_account_id where i.id = ?",
                Long.class, suspended.may().getId());
    }

    private long closureEventsSince(Timestamp since) {
        return jdbc.queryForObject("select count(*) from event_publication where event_type like '%EnrollmentClosedWhileSuspendedEvent' and publication_date >= ?", Long.class, since);
    }

    @Test
    void aCutAfterTheWithdrawalRollsBackTheWithdrawalAndTheEventAndTheNextRunConvergesWithoutTouchingTheAccount() {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Suspended suspended = suspendedEnrollmentWithAnEndedCycle();
        Timestamp start = jdbc.queryForObject("select now()", Timestamp.class);
        long changesBefore = standingChanges(suspended);
        long entriesBefore = accountEntries(suspended);
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("cut after the withdrawal");
        }).when(withdrawalPort).withdrawForNonpayment(any());

        SuspendedEnrollmentClosureReport cut = closeOn(CLOSING_DAY);

        assertThat(cut.failures()).hasSize(1);
        assertThat(cut.closed()).isZero();
        assertThat(enrollmentStatus(suspended)).isEqualTo("ENROLLED");
        assertThat(standingStatus(suspended)).isEqualTo("SUSPENDED");
        assertThat(standingChanges(suspended)).isEqualTo(changesBefore);
        assertThat(closureEventsSince(start)).isZero();
        assertThat(creditNotes(suspended)).isZero();
        assertThat(accountEntries(suspended)).isEqualTo(entriesBefore);

        reset(withdrawalPort);
        SuspendedEnrollmentClosureReport retry = closeOn(CLOSING_DAY.plusDays(1));
        long changesAfterRetry = standingChanges(suspended);
        SuspendedEnrollmentClosureReport third = closeOn(CLOSING_DAY.plusDays(2));

        assertThat(retry.failures()).isEmpty();
        assertThat(retry.closed()).isEqualTo(1);
        assertThat(enrollmentStatus(suspended)).isEqualTo("WITHDRAWN");
        assertThat(changesAfterRetry).isEqualTo(changesBefore + 1);
        assertThat(third.closed()).isZero();
        assertThat(standingChanges(suspended)).isEqualTo(changesAfterRetry);
        assertThat(creditNotes(suspended)).isZero();
        assertThat(accountEntries(suspended)).isEqualTo(entriesBefore);
        assertThat(paymentStatusOf(suspended.may().getId())).isEqualTo("PENDING");
        assertThat(paymentStatusOf(suspended.june().getId())).isEqualTo("PENDING");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void theClosureEventDeliveredAgainDoesNotDuplicateTheStandingHistoryNorTouchTheAccount() {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Suspended suspended = suspendedEnrollmentWithAnEndedCycle();
        closeOn(CLOSING_DAY);
        long changesAfterFirst = standingChanges(suspended);
        long entriesAfterFirst = accountEntries(suspended);
        EnrollmentClosedWhileSuspendedEvent redelivered = EnrollmentClosedWhileSuspendedEvent.closedOn(EnrollmentKind.PROGRAM, suspended.enrollmentId(), CLOSING_DAY);

        AopTestUtils.<EnrollmentPaymentStandingOnEnrollmentClosedListener>getUltimateTargetObject(closedListener).recordWithdrawalForNonpayment(redelivered);
        AopTestUtils.<EnrollmentPaymentStandingOnEnrollmentClosedListener>getUltimateTargetObject(closedListener).recordWithdrawalForNonpayment(redelivered);
        AopTestUtils.<EnrollmentPaymentStandingOnEnrollmentClosedListener>getUltimateTargetObject(closedListener)
                .recordWithdrawalForNonpayment(EnrollmentClosedWhileSuspendedEvent.closedOn(EnrollmentKind.PROGRAM, suspended.enrollmentId(), CLOSING_DAY.plusDays(1)));

        assertThat(enrollmentStatus(suspended)).isEqualTo("WITHDRAWN");
        assertThat(changesAfterFirst).isPositive();
        assertThat(standingChanges(suspended)).isEqualTo(changesAfterFirst);
        assertThat(accountEntries(suspended)).isEqualTo(entriesAfterFirst);
        assertThat(creditNotes(suspended)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from processed_effect where event_id = ?", Long.class, redelivered.eventId())).isEqualTo(1L);
        invariants.assertAllBillingInvariantsHold();
    }
}
