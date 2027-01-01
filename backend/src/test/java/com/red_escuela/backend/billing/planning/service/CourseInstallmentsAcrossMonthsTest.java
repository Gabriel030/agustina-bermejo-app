package com.red_escuela.backend.billing.planning.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingQuery;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLine;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingRequestFactory;
import com.red_escuela.backend.billing.repository.PaymentPlanSelectionRepository;
import com.red_escuela.backend.billing.service.CourseInvoicePlanningContextLoader;
import com.red_escuela.backend.billing.service.RecurringFeeWindowService;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-581")
class CourseInstallmentsAcrossMonthsTest {

    private static final long ENROLLMENT_ID = 1L;
    private static final long EDITION_ID = 5L;

    private final MutableClock clock = MutableClock.INSTANCE;
    private final CourseEnrollmentRepository enrollmentRepository = mock(CourseEnrollmentRepository.class);
    private final CourseCatalogFinder courseCatalogFinder = mock(CourseCatalogFinder.class);
    private final PaymentPlanSelectionRepository selectionRepository = mock(PaymentPlanSelectionRepository.class);
    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
    private final BillingConfigurationReader configurationReader = mock(BillingConfigurationReader.class, RETURNS_DEEP_STUBS);
    private final CourseEnrollment enrollment = mock(CourseEnrollment.class, RETURNS_DEEP_STUBS);
    private final Course course = mock(Course.class);
    private final Term term = mock(Term.class);
    private final List<Invoice> invoices = new ArrayList<>();
    private final CourseEnrollmentFinder finder = new CourseEnrollmentFinder(enrollmentRepository, courseCatalogFinder);
    private final CourseInvoicePlanningContextLoader loader = new CourseInvoicePlanningContextLoader(finder, selectionRepository,
            invoiceRepository, configurationReader, mock(EnrollmentPaymentStandingQuery.class));
    private final CourseMonthlyInvoicePlanner planner = new CourseMonthlyInvoicePlanner();
    private PaymentPlanSelection selection;

    @AfterEach
    void releaseClock() {
        clock.reset();
    }

    @Test
    @Tag("D-580")
    void courseStartingInAugustIsNotBilledBeforeAugust() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 3), null);

        runMonthly(YearMonth.of(2026, 3), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 8), 5));
    }

    @Test
    void courseCrossingTheYearBillsItsFullDurationAndThenStops() {
        givenCourse(LocalDate.of(2026, 11, 15), 3);
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 11), null);

        runMonthly(YearMonth.of(2026, 11), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 11), 3));
    }

    @Test
    void courseStartingMidOctoberIsBilledUntilFebruary() {
        givenCourse(LocalDate.of(2026, 10, 15), 5);
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 10), null);

        runMonthly(YearMonth.of(2026, 10), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 10), 5));
    }

    @Test
    void admissionBeforeTheStartIsTheFirstMonthInstallment() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);
        chargeAdmissionOn(LocalDate.of(2026, 5, 10));
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 5), null);

        runMonthly(YearMonth.of(2026, 5), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 8), 5));
    }

    @Test
    void admissionAfterTheStartIsChargedInTheCurrentMonth() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);

        chargeAdmissionOn(LocalDate.of(2026, 9, 2));

        assertThat(billedMonths()).containsExactly(YearMonth.of(2026, 9));
    }

    @Test
    void anInvoiceOutsideTheRangeStillCountsTowardsTheTotal() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);
        invoices.add(invoice(YearMonth.of(2026, 3), InvoiceIssuingReason.COURSE_MONTHLY_RUN));
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 3), null);

        runMonthly(YearMonth.of(2026, 3), YearMonth.of(2027, 6));

        assertThat(billedMonths()).hasSize(5);
        assertThat(remainingInvoices()).isZero();
    }

    @Test
    void upfrontPaymentBeforeTheStartCoversTheWholeCourseWithoutRepeatingTheAdmission() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);
        chargeAdmissionOn(LocalDate.of(2026, 5, 10));
        givenPlan(PaymentPlanCadence.ANNUAL_UPFRONT, YearMonth.of(2026, 5), remainingInvoices());

        runMonthly(YearMonth.of(2026, 5), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 8), 5));
    }

    @Test
    void upfrontPaymentAfterTheStartCoversTheWholeCourseWithoutRepeatingTheAdmission() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);
        chargeAdmissionOn(LocalDate.of(2026, 8, 20));
        givenPlan(PaymentPlanCadence.ANNUAL_UPFRONT, YearMonth.of(2026, 8), remainingInvoices());

        runMonthly(YearMonth.of(2026, 8), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 8), 5));
    }

    @Test
    void upfrontPaymentWithoutAdmissionStartsWithTheCourse() {
        givenCourse(LocalDate.of(2026, 8, 15), 5);
        givenPlan(PaymentPlanCadence.ANNUAL_UPFRONT, YearMonth.of(2026, 5), 5);

        runMonthly(YearMonth.of(2026, 5), YearMonth.of(2026, 5));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 8), 5));
    }

    @Test
    void withdrawalInTheSecondMonthStopsTheFollowingInstallments() {
        givenCourse(LocalDate.of(2026, 10, 15), 5);
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 10), null);
        runMonthly(YearMonth.of(2026, 10), YearMonth.of(2026, 11));

        when(enrollment.getStatus()).thenReturn(EnrollmentStatus.WITHDRAWN);
        runMonthly(YearMonth.of(2026, 12), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactlyElementsOf(months(YearMonth.of(2026, 10), 2));
    }

    @Test
    void enrollmentWithoutEditionStartKeepsBillingFromTheTerm() {
        givenCourse(null, 4);
        givenPlan(PaymentPlanCadence.MONTHLY, YearMonth.of(2026, 11), null);

        runMonthly(YearMonth.of(2026, 11), YearMonth.of(2027, 6));

        assertThat(billedMonths()).containsExactly(YearMonth.of(2026, 11), YearMonth.of(2026, 12));
    }

    @Test
    void aCourseStillRunningAfterItsTermIsNotReportedAsEnded() {
        givenCourse(LocalDate.of(2026, 11, 15), 3);
        when(enrollmentRepository.findAllById(any())).thenReturn(List.of(enrollment));

        assertThat(finder.findEndViewsByIds(List.of(ENROLLMENT_ID)).getFirst().courseEndDate()).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    private void givenCourse(LocalDate editionStart, int durationMonths) {
        when(term.getStartDate()).thenReturn(LocalDateTime.of(2026, 3, 1, 0, 0));
        when(term.getEndDate()).thenReturn(LocalDateTime.of(2026, 12, 20, 0, 0));
        when(course.getId()).thenReturn(3L);
        when(course.getCurrency()).thenReturn(Currency.ARS);
        when(course.getDurationMonths()).thenReturn(durationMonths);
        when(course.getTerm()).thenReturn(term);
        when(enrollment.getId()).thenReturn(ENROLLMENT_ID);
        when(enrollment.getCourse()).thenReturn(course);
        when(enrollment.getStatus()).thenReturn(EnrollmentStatus.ENROLLED);
        when(enrollment.getAcademicOfferingCycleId()).thenReturn(EDITION_ID);
        when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));
        when(courseCatalogFinder.findEditionDates(EDITION_ID)).thenReturn(Optional.of(new CourseEditionDatesView(editionStart, null))
                .filter(dates -> dates.startDate() != null));
        when(invoiceRepository.findByCourseEnrollmentIdOrderByPeriod(ENROLLMENT_ID)).thenReturn(invoices);
    }

    private void givenPlan(PaymentPlanCadence cadence, YearMonth selectedFrom, Integer scopeMonths) {
        PaymentPlanOption option = mock(PaymentPlanOption.class);
        when(option.getCadence()).thenReturn(cadence);
        selection = new PaymentPlanSelection();
        selection.setPaymentPlanOption(option);
        selection.setEffectiveFrom(selectedFrom);
        selection.setScopeMonths(scopeMonths);
        when(selectionRepository.findActiveForCourseEnrollment(any(), any())).thenReturn(Optional.of(selection));
    }

    private void chargeAdmissionOn(LocalDate today) {
        clock.setDate(today);
        LocalDate editionStart = courseCatalogFinder.findEditionDates(EDITION_ID).map(CourseEditionDatesView::startDate).orElse(null);
        YearMonth period = InvoiceIssuingRequestFactory.createCourseAdmissionRequest(1L, 3L, EDITION_ID, editionStart, LocalDate.now(clock)).period();
        invoices.add(invoice(period, InvoiceIssuingReason.COURSE_ADMISSION));
    }

    private void runMonthly(YearMonth from, YearMonth to) {
        for (YearMonth month = from; !month.isAfter(to); month = month.plusMonths(1)) {
            clock.setDate(month.atDay(15));
            var context = loader.load(ENROLLMENT_ID, month, LocalDate.now(clock));
            planner.planInvoicesForMonth(context.facts()).charges()
                    .forEach(charge -> invoices.add(invoice(charge.period(), InvoiceIssuingReason.COURSE_MONTHLY_RUN)));
        }
    }

    private int remainingInvoices() {
        RecurringFeeWindowService windows = new RecurringFeeWindowService(invoiceRepository, null, null, null, clock);
        return windows.remainingInvoices(finder.requireBilling(ENROLLMENT_ID));
    }

    private List<YearMonth> billedMonths() {
        return invoices.stream().map(Invoice::getPeriod).sorted().toList();
    }

    private static List<YearMonth> months(YearMonth first, int count) {
        List<YearMonth> months = new ArrayList<>();
        for (int offset = 0; offset < count; offset++) {
            months.add(first.plusMonths(offset));
        }
        return months;
    }

    private static Invoice invoice(YearMonth period, InvoiceIssuingReason reason) {
        InvoiceLine line = mock(InvoiceLine.class);
        when(line.getChargeKeyReleased()).thenReturn(false);
        Invoice invoice = mock(Invoice.class);
        when(invoice.getFeeType()).thenReturn(FeeType.MONTHLY_INSTALLMENT);
        when(invoice.getPrimaryLine()).thenReturn(line);
        when(invoice.getPeriod()).thenReturn(period);
        when(invoice.getIssuingReason()).thenReturn(reason);
        return invoice;
    }
}
