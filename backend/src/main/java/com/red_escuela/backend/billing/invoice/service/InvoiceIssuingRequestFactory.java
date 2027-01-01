package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.configuration.domain.YearBillingTerms;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.billing.planning.domain.YearCycle;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;

import java.time.LocalDate;
import java.time.YearMonth;

public final class InvoiceIssuingRequestFactory {

    private static final String PROCESS_NAME = "billing";

    private InvoiceIssuingRequestFactory() {
    }

    public static InvoiceIssuingRequest createProgramAdmissionRequest(Long studentId, Long programId, ProgramCohortView cohort, ProgramYearBillingTemplate template, YearBillingTerms terms, LocalDate today) {
        YearMonth entryMonth = YearMonth.from(cohort.cursadaStart());
        int slot = YearCycle.of(template, terms, entryMonth.getYear()).slotOf(entryMonth);
        return new InvoiceIssuingRequest(studentId, null, null, programId, null, cohort.id(), FeeType.ENROLLMENT_FEE, entryMonth, today.plusDays(terms.lateEnrollmentFeeDueDays()), today,
                InvoiceIssuingReason.PROGRAM_ADMISSION, null, template.getId(), slot, true, null, null, null, null, null, actor());
    }

    public static InvoiceIssuingRequest createCourseAdmissionRequest(Long studentId, Long courseId, Long academicOfferingCycleId,
                                                                    LocalDate courseStart, LocalDate today) {
        return new InvoiceIssuingRequest(studentId, null, null, null, courseId, null, FeeType.MONTHLY_INSTALLMENT, firstCourseInstallmentPeriod(courseStart, today), today, today,
                InvoiceIssuingReason.COURSE_ADMISSION, null, null, null, false, null, null, null, null, null, actor(), courseStart, academicOfferingCycleId);
    }

    public static InvoiceIssuingRequest createProgramEnrollmentRequest(ProgramEnrollmentBilling enrollment, PaymentPlanSelection selection, PlannedInvoice planned,
                                                                       InvoiceIssuingReason reason) {
        return new InvoiceIssuingRequest(enrollment.studentId(), enrollment.id(), null, enrollment.programId(), null,
                enrollment.cohortId(),
                planned.kind(), planned.period(), planned.dueDate(), planned.priceDate(), reason, selection == null ? null : selection.getId(),
                planned.templateId(), planned.slot(), planned.entry(), null, null, null, null, null, actor());
    }

    public static InvoiceIssuingRequest createAdvanceEnrollmentFeeRequest(ProgramEnrollmentBilling enrollment, PaymentPlanSelection selection, PlannedInvoice planned,
                                                                          StatusChangeActor requestedBy) {
        return new InvoiceIssuingRequest(enrollment.studentId(), enrollment.id(), null, enrollment.programId(), null,
                enrollment.cohortId(),
                planned.kind(), planned.period(), planned.dueDate(), planned.priceDate(), InvoiceIssuingReason.ENROLLMENT_FEE_ADVANCE,
                selection == null ? null : selection.getId(), planned.templateId(), planned.slot(), false, null, null, null, null, null, requestedBy);
    }

    public static InvoiceIssuingRequest createCourseEnrollmentRequest(CourseEnrollmentBilling enrollment, PaymentPlanSelection selection, PlannedInvoice planned) {
        InvoiceIssuingReason reason = planned.upfront() ? InvoiceIssuingReason.COURSE_UPFRONT_RUN : InvoiceIssuingReason.COURSE_MONTHLY_RUN;
        return new InvoiceIssuingRequest(enrollment.studentId(), null, enrollment.id(), null, enrollment.courseId(), null,
                FeeType.MONTHLY_INSTALLMENT, planned.period(), planned.dueDate(), planned.priceDate(), reason, selection == null ? null : selection.getId(),
                null, null, false, null, null, null, null, null, actor(), enrollment.courseStartDate(), enrollment.academicOfferingCycleId());
    }

    public static InvoiceIssuingRequest createProgramAdHocRequest(ProgramEnrollmentBilling enrollment, FeeType feeType, LocalDate dueDate, NonNegativeMoney amount,
                                                                  String description, Long subjectId, Long examBoardRegistrationId, String idempotencyKey) {
        return new InvoiceIssuingRequest(enrollment.studentId(), enrollment.id(), null, enrollment.programId(), null, null, feeType,
                YearMonth.from(dueDate), dueDate, dueDate, InvoiceIssuingReason.AD_HOC_CHARGE, null, null, null, false, amount, description, subjectId,
                examBoardRegistrationId, idempotencyKey, actor());
    }

    public static InvoiceIssuingRequest createCourseAdHocRequest(CourseEnrollmentBilling enrollment, FeeType feeType, LocalDate dueDate, NonNegativeMoney amount,
                                                                 String description, Long subjectId, Long examBoardRegistrationId, String idempotencyKey) {
        return new InvoiceIssuingRequest(enrollment.studentId(), null, enrollment.id(), null, enrollment.courseId(), null, feeType,
                YearMonth.from(dueDate), dueDate, dueDate, InvoiceIssuingReason.AD_HOC_CHARGE, null, null, null, false, amount, description, subjectId,
                examBoardRegistrationId, idempotencyKey, actor());
    }

    private static YearMonth firstCourseInstallmentPeriod(LocalDate courseStart, LocalDate today) {
        LocalDate latest = courseStart != null && courseStart.isAfter(today) ? courseStart : today;
        return YearMonth.from(latest);
    }

    private static StatusChangeActor actor() {
        return new StatusChangeActor(null, PROCESS_NAME);
    }
}
