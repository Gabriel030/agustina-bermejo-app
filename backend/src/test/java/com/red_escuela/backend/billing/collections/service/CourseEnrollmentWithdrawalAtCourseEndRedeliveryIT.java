package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.domain.EnrollmentClosedWhileSuspendedEvent;
import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import com.red_escuela.backend.billing.run.domain.BillingRunStepOutcome;
import com.red_escuela.backend.billing.run.operation.TermEndWithdrawalBillingRunStep;
import com.red_escuela.backend.shared.module.CourseEnrollmentNonpaymentWithdrawalPort;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

@Tag("D-123")
@Tag("D-142")
@Tag("D-293")
@SlowTest(reason = "Shares the heavy Spring context of the late fee scenario hierarchy: when it is the first class of its shard it absorbs the whole context start-up")
class CourseEnrollmentWithdrawalAtCourseEndRedeliveryIT extends AbstractLateFeeScenarioIT {

    @Autowired
    private TermEndWithdrawalBillingRunStep termEndStep;
    @Autowired
    private EnrollmentPaymentStandingOnEnrollmentClosedListener closedListener;
    @MockitoSpyBean
    private CourseEnrollmentNonpaymentWithdrawalPort withdrawalPort;

    @AfterEach
    void resetSpy() {
        reset(withdrawalPort);
    }

    private void arrangeSuspendedCourseEndingOn(int year, LocalDate courseEnd) {
        jdbc.update("update course_enrollment set status = 'WITHDRAWN', withdrawal_effective_date = date '2000-01-01' where id in (select course_enrollment_id from enrollment_payment_standing where status = 'SUSPENDED')");
        arrange(year);
        publishDefaults(year);
        jdbc.update("update term set end_date = ?::timestamp where id = ?", courseEnd + " 00:00:00", term.getId());
        jdbc.update("insert into enrollment_payment_standing (course_enrollment_id, student_id, status, suspended_since, last_closed_month) "
                + "values (?, ?, 'SUSPENDED', date '" + year + "-04-01', date '" + year + "-04-01')", enrollment.getId(), student.getId());
    }

    private BillingRunStepOutcome runTermEndStepOn(LocalDate businessDate) {
        MutableClock.INSTANCE.setDate(businessDate);
        BillingRunStepOutcome outcome = termEndStep.runStepForBusinessDate(businessDate);
        awaitEventsDrained();
        return outcome;
    }

    private String enrollmentStatus() {
        return jdbc.queryForObject("select status from course_enrollment where id = ?", String.class, enrollment.getId());
    }

    private String standingStatus() {
        return jdbc.queryForObject("select status from enrollment_payment_standing where course_enrollment_id = ?", String.class, enrollment.getId());
    }

    private long standingChanges() {
        return jdbc.queryForObject("select count(*) from enrollment_payment_status_change c join enrollment_payment_standing s on s.id = c.standing_id "
                + "where s.course_enrollment_id = ?", Long.class, enrollment.getId());
    }

    private void deliverClosure(EnrollmentClosedWhileSuspendedEvent event) {
        AopTestUtils.<EnrollmentPaymentStandingOnEnrollmentClosedListener>getUltimateTargetObject(closedListener).recordWithdrawalForNonpayment(event);
    }

    @Test
    void theClosureEventDeliveredAgainDoesNotDuplicateTheStandingHistory() {
        arrangeSuspendedCourseEndingOn(2124, d(2124, 6, 30));
        runTermEndStepOn(d(2124, 7, 1));
        String standingAfterFirst = standingStatus();
        long changesAfterFirst = standingChanges();
        EnrollmentClosedWhileSuspendedEvent redelivered = EnrollmentClosedWhileSuspendedEvent.closedOn(EnrollmentKind.COURSE, enrollment.getId(), d(2124, 7, 1));

        deliverClosure(redelivered);
        deliverClosure(redelivered);
        deliverClosure(EnrollmentClosedWhileSuspendedEvent.closedOn(EnrollmentKind.COURSE, enrollment.getId(), d(2124, 7, 2)));

        assertThat(enrollmentStatus()).isEqualTo("WITHDRAWN");
        assertThat(standingStatus()).isEqualTo(standingAfterFirst);
        assertThat(standingChanges()).isEqualTo(changesAfterFirst);
        assertThat(jdbc.queryForObject("select count(*) from processed_effect where event_id = ?", Long.class, redelivered.eventId())).isEqualTo(1L);
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void aCutAfterTheWithdrawalRollsBackTheWithdrawalAndTheEventAndTheNextRunConverges() {
        arrangeSuspendedCourseEndingOn(2125, d(2125, 6, 30));
        java.sql.Timestamp testStart = jdbc.queryForObject("select now()", java.sql.Timestamp.class);
        long publicationsBefore = pendingPublicationsSinceScenarioStart();
        long changesBefore = standingChanges();
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("cut after the withdrawal");
        }).when(withdrawalPort).withdrawForNonpayment(any(), any());

        BillingRunStepOutcome cut = runTermEndStepOn(d(2125, 7, 1));

        assertThat(cut.candidates()).isEqualTo(1);
        assertThat(cut.failed()).isEqualTo(1);
        assertThat(enrollmentStatus()).isEqualTo("ENROLLED");
        assertThat(standingStatus()).isEqualTo("SUSPENDED");
        assertThat(standingChanges()).isEqualTo(changesBefore);
        assertThat(pendingPublicationsSinceScenarioStart()).isEqualTo(publicationsBefore);
        assertThat(jdbc.queryForObject("select count(*) from event_publication where event_type like '%EnrollmentClosedWhileSuspendedEvent' and publication_date >= ?",
                Long.class, testStart)).isZero();

        reset(withdrawalPort);
        BillingRunStepOutcome retry = runTermEndStepOn(d(2125, 7, 2));
        long changesAfterRetry = standingChanges();
        BillingRunStepOutcome third = runTermEndStepOn(d(2125, 7, 3));

        assertThat(retry.failed()).isZero();
        assertThat(enrollmentStatus()).isEqualTo("WITHDRAWN");
        assertThat(jdbc.queryForObject("select withdrawal_effective_date::text from course_enrollment where id = ?", String.class, enrollment.getId())).isEqualTo("2125-06-30");
        assertThat(changesAfterRetry).isEqualTo(changesBefore + 1);
        assertThat(third.candidates()).isZero();
        assertThat(standingChanges()).isEqualTo(changesAfterRetry);
        invariants.assertAllBillingInvariantsHold();
    }
}
