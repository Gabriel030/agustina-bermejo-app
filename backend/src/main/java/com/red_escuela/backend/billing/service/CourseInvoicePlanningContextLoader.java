package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingQuery;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.planning.domain.CourseInvoicePlanningFacts;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.repository.PaymentPlanSelectionRepository;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class CourseInvoicePlanningContextLoader {
    private final CourseEnrollmentFinder courseEnrollmentFinder;
    private final PaymentPlanSelectionRepository selectionRepository;
    private final InvoiceRepository invoiceRepository;
    private final BillingConfigurationReader configurationReader;
    private final EnrollmentPaymentStandingQuery standingQuery;

    public CourseInvoicePlanningContextLoader(CourseEnrollmentFinder courseEnrollmentFinder, PaymentPlanSelectionRepository selectionRepository,
                                     InvoiceRepository invoiceRepository, BillingConfigurationReader configurationReader,
                                     EnrollmentPaymentStandingQuery standingQuery) {
        this.standingQuery = standingQuery;
        this.courseEnrollmentFinder = courseEnrollmentFinder;
        this.selectionRepository = selectionRepository;
        this.invoiceRepository = invoiceRepository;
        this.configurationReader = configurationReader;
    }

    public record CourseContext(CourseInvoicePlanningFacts facts, PaymentPlanSelection selection, CourseEnrollmentBilling enrollment) {
    }

    public CourseContext load(Long enrollmentId, YearMonth month, LocalDate today) {
        return load(enrollmentId, month, today, today);
    }

    public CourseContext load(Long enrollmentId, YearMonth month, LocalDate today, LocalDate issueDate) {
        CourseEnrollmentBilling enrollment = courseEnrollmentFinder.requireBilling(enrollmentId);
        PaymentPlanSelection selection = selectionRepository.findActiveForCourseEnrollment(enrollmentId, month).orElse(null);
        PaymentPlanCadence cadence = selection == null ? null : selection.getPaymentPlanOption().getCadence();
        List<Invoice> recurring = invoiceRepository.findByCourseEnrollmentIdOrderByPeriod(enrollmentId).stream()
                .filter(i -> i.getFeeType() == FeeType.MONTHLY_INSTALLMENT && !i.getPrimaryLine().getChargeKeyReleased()).toList();
        Set<YearMonth> periods = recurring.stream().map(Invoice::getPeriod).collect(Collectors.toSet());
        boolean suspended = standingQuery.findStandingOfCourseEnrollment(enrollment.id())
                .map(standing -> standing.status().stopsBilling()).orElse(false);
        CourseInvoicePlanningFacts facts = new CourseInvoicePlanningFacts(enrollmentId, month, today, enrollment.status() == EnrollmentStatus.ENROLLED, suspended,
                selection != null, cadence, selection == null ? null : firstUpfrontPeriod(selection.getEffectiveFrom(), enrollment, recurring), selection == null ? null : selection.getScopeMonths(),
                enrollment::termContains, enrollment.durationMonths(), periods, recurring.size(), configurationReader.courseTermsEffectiveOn(enrollment.courseId(), today).monthlyInstallmentDueDays(), issueDate,
                unbilledSinceAdmission(recurring));
        return new CourseContext(facts, selection, enrollment);
    }

    private static YearMonth unbilledSinceAdmission(List<Invoice> recurring) {
        if (recurring.isEmpty() || recurring.stream().anyMatch(i -> i.getIssuingReason() != InvoiceIssuingReason.COURSE_ADMISSION)) {
            return null;
        }
        return recurring.stream().map(Invoice::getPeriod).max(Comparator.naturalOrder()).orElseThrow().plusMonths(1);
    }

    private static YearMonth firstUpfrontPeriod(YearMonth selectedFrom, CourseEnrollmentBilling enrollment, List<Invoice> recurring) {
        Stream<YearMonth> afterAdmission = recurring.stream()
                .filter(i -> i.getIssuingReason() == InvoiceIssuingReason.COURSE_ADMISSION)
                .map(i -> i.getPeriod().plusMonths(1));
        return Stream.concat(Stream.of(selectedFrom, enrollment.termStart()), afterAdmission)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }
}
