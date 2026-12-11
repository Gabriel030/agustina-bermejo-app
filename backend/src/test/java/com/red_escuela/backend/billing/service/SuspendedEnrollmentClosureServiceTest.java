package com.red_escuela.backend.billing.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.billing.configuration.domain.YearBillingTerms;
import com.red_escuela.backend.billing.configuration.service.YearCycleFactory;
import com.red_escuela.backend.billing.collections.domain.EnrollmentClosedWhileSuspendedEvent;
import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import org.springframework.context.ApplicationEventPublisher;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingQuery;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.billing.collections.repository.EnrollmentPaymentStandingRepository;
import com.red_escuela.backend.billing.entity.EnrollmentPaymentStatus;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.planning.domain.YearCycle;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import com.red_escuela.backend.enrollment.api.EnrollmentWithdrawalBillingPort;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.WithdrawalCause;
import com.red_escuela.backend.enrollment.api.WithdrawnEnrollmentFacts;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.service.EnrollmentWithdrawalDateResolver;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentNonpaymentWithdrawalPortAdapter;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentService;
import com.red_escuela.backend.identity.entity.Student;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.mockito.ArgumentMatchers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-142")
@Tag("D-147")
@Tag("D-296")
@Tag("D-249")
class SuspendedEnrollmentClosureServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Long ENROLLMENT_ID = 10L;
    private static final Long PROGRAM_ID = 3L;

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger closureLogger = (Logger) LoggerFactory.getLogger(SuspendedEnrollmentClosureService.class);
    private final ProgramEnrollmentRepository enrollments = mock(ProgramEnrollmentRepository.class);
    private final InvoiceRepository invoices = mock(InvoiceRepository.class);
    private final EnrollmentWithdrawalBillingPort port = mock(EnrollmentWithdrawalBillingPort.class);
    private final EnrollmentPaymentStandingRepository standingRepository = mock(EnrollmentPaymentStandingRepository.class);
    private final EnrollmentPaymentStandingQuery standingQuery = mock(EnrollmentPaymentStandingQuery.class);

    private ProgramEnrollment suspendedEnrollment(LocalDateTime enrolledAt) {
        Student student = new Student();
        student.setId(41L);
        Program program = new Program();
        program.setId(PROGRAM_ID);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setId(ENROLLMENT_ID);
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(enrolledAt);
        when(standingRepository.findSuspendedProgramEnrollmentIds()).thenReturn(List.of(ENROLLMENT_ID));
        when(enrollments.findAllById(List.of(ENROLLMENT_ID))).thenReturn(List.of(enrollment));
        when(standingQuery.findStandingOfProgramEnrollment(ENROLLMENT_ID)).thenReturn(Optional.of(new EnrollmentPaymentStandingView(ENROLLMENT_ID, 41L,
                EnrollmentPaymentStatus.SUSPENDED, LocalDate.of(2027, 4, 1), LocalDateTime.of(2027, 4, 12, 10, 0))));
        when(enrollments.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));
        when(enrollments.findByIdForUpdate(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));
        return enrollment;
    }

    private SuspendedEnrollmentClosureService serviceAt(LocalDateTime localNow) {
        Clock clock = Clock.fixed(localNow.atZone(ZONE).toInstant(), ZONE);
        ProgramYearBillingTemplateRepository templates = mock(ProgramYearBillingTemplateRepository.class);
        ProgramYearBillingTemplate template = mock(ProgramYearBillingTemplate.class);
        when(templates.findAllByProgramId(PROGRAM_ID)).thenReturn(List.of(template));
        YearCycleFactory cycleFactory = mock(YearCycleFactory.class);
        when(template.termYear()).thenReturn(2027);
        YearCycle cycle = YearCycle.of(template, YearBillingTerms.initial(0), 2027);
        when(cycleFactory.cyclesOf(any(), anyInt())).thenReturn(List.of(cycle));
        ProgramEnrollmentService enrollmentService = new ProgramEnrollmentService(enrollments, null, null, null, null, null, null, null, null, null,
                new EnrollmentWithdrawalDateResolver(clock), port, null,
                mock(com.red_escuela.backend.enrollment.service.ProgramEnrollmentSectionWithdrawer.class), null, clock);
        logs.start();
        closureLogger.addAppender(logs);
        return new SuspendedEnrollmentClosureService(new ProgramEnrollmentFinder(enrollments), templates, mock(AcademicOfferingFinder.class), invoices,
                new ProgramEnrollmentNonpaymentWithdrawalPortAdapter(enrollmentService), clock,
                mock(PlatformTransactionManager.class), cycleFactory, eventPublisher, standingRepository, standingQuery);
    }

    @AfterEach
    void detachLogs() {
        closureLogger.detachAppender(logs);
        logs.stop();
    }

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

    @Test
    void theLastDayOfTheCycleDoesNotCloseTheSuspendedEnrollment() {
        ProgramEnrollment enrollment = suspendedEnrollment(LocalDateTime.of(2027, 3, 1, 10, 0));

        int closed = serviceAt(LocalDateTime.of(2027, 12, 31, 23, 59)).closeFinishedCycles();

        assertThat(closed).isZero();
        assertThat(enrollment.getStatus()).isEqualTo(ProgramEnrollmentStatus.ENROLLED);
        verifyNoInteractions(port);
        verifyNoInteractions(invoices);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void theDayAfterTheCycleClosesItNotifiesBillingWithTheNonpaymentCauseAndTouchesNoInvoice() {
        ProgramEnrollment enrollment = suspendedEnrollment(LocalDateTime.of(2027, 3, 1, 10, 0));

        int closed = serviceAt(LocalDateTime.of(2028, 1, 1, 0, 30)).closeFinishedCycles();

        assertThat(closed).isEqualTo(1);
        assertThat(enrollment.getStatus()).isEqualTo(ProgramEnrollmentStatus.WITHDRAWN);
        assertThat(enrollment.getWithdrawnByPersonId()).isNull();
        assertThat(enrollment.getWithdrawalEffectiveDate()).isEqualTo(LocalDate.of(2028, 1, 1));
        verify(port).registerWithdrawalForBilling(nonpaymentOn(LocalDate.of(2028, 1, 1)));
        verify(eventPublisher).publishEvent(ArgumentMatchers.<Object>argThat(published -> published instanceof EnrollmentClosedWhileSuspendedEvent event
                && event.eventId() != null && event.kind() == EnrollmentKind.PROGRAM && event.enrollmentId().equals(enrollment.getId())
                && event.businessDate().equals(LocalDate.of(2028, 1, 1))));
        verifyNoInteractions(invoices);
    }

    @Test
    void aWithdrawalRejectedByTheDateRuleIsLoggedAsWarningWithTheEnrollmentAndTheViolationAndChangesNothing() {
        ProgramEnrollment enrollment = suspendedEnrollment(LocalDateTime.of(2028, 6, 1, 10, 0));

        int closed = serviceAt(LocalDateTime.of(2028, 1, 1, 0, 30)).closeFinishedCycles();

        assertThat(closed).isZero();
        assertThat(enrollment.getStatus()).isEqualTo(ProgramEnrollmentStatus.ENROLLED);
        verifyNoInteractions(port);
        assertThat(logs.list).filteredOn(event -> event.getLevel() == Level.WARN).singleElement().satisfies(event -> {
            assertThat(event.getFormattedMessage()).contains("inscripcion=10").contains("WITHDRAWAL_DATE_OUT_OF_ALLOWED_RANGE");
        });
        assertThat(logs.list).filteredOn(event -> event.getLevel() == Level.ERROR).isEmpty();
    }

    @Test
    void anUnexpectedFailureIsStillLoggedAsErrorWithTheStackTrace() {
        suspendedEnrollment(LocalDateTime.of(2027, 3, 1, 10, 0));
        doAnswer(invocation -> {
            throw new IllegalStateException("boom");
        }).when(port).registerWithdrawalForBilling(any());

        int closed = serviceAt(LocalDateTime.of(2028, 1, 1, 0, 30)).closeFinishedCycles();

        assertThat(closed).isZero();
        assertThat(logs.list).filteredOn(event -> event.getLevel() == Level.ERROR).singleElement()
                .satisfies(event -> assertThat(event.getThrowableProxy().getMessage()).isEqualTo("boom"));
    }

    @Test
    void aPausedSuspendedEnrollmentIsClosedLikeAnEnrolledOne() {
        ProgramEnrollment enrollment = suspendedEnrollment(LocalDateTime.of(2027, 3, 1, 10, 0));
        enrollment.setStatus(ProgramEnrollmentStatus.PAUSED);

        var report = serviceAt(LocalDateTime.of(2028, 1, 1, 0, 30)).closeFinishedCyclesReportingFailures();

        assertThat(report.closed()).isEqualTo(1);
        assertThat(enrollment.getStatus()).isEqualTo(ProgramEnrollmentStatus.WITHDRAWN);
    }

    @Test
    void aSuspendedEnrollmentThatIsNeitherEnrolledNorPausedIsNotEvenACandidate() {
        ProgramEnrollment enrollment = suspendedEnrollment(LocalDateTime.of(2027, 3, 1, 10, 0));
        enrollment.setStatus(ProgramEnrollmentStatus.COMPLETED);

        var report = serviceAt(LocalDateTime.of(2028, 1, 1, 0, 30)).closeFinishedCyclesReportingFailures();

        assertThat(report.candidates()).isZero();
        assertThat(report.closed()).isZero();
        assertThat(enrollment.getStatus()).isEqualTo(ProgramEnrollmentStatus.COMPLETED);
        verifyNoInteractions(port);
    }

    private static WithdrawnEnrollmentFacts nonpaymentOn(LocalDate date) {
        return WithdrawnEnrollmentFacts.ofProgramEnrollment(41L, ENROLLMENT_ID, date, date, WithdrawalCause.NONPAYMENT);
    }
}
