package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-576")
class InvoiceIssuingRequestFactoryTest {

    private static final CourseEnrollmentBilling ENROLLMENT = new CourseEnrollmentBilling(1L, 2L, 3L, Currency.ARS, EnrollmentStatus.ENROLLED, 6, YearMonth.of(2031, 3),
            YearMonth.of(2031, 8), LocalDate.of(2031, 2, 1), null, null);

    private static PlannedInvoice installment(boolean upfront) {
        return new PlannedInvoice(FeeType.MONTHLY_INSTALLMENT, YearMonth.of(2031, 3), LocalDate.of(2031, 3, 20), LocalDate.of(2031, 3, 1), null, null, "cuota 1 del curso", false,
                upfront);
    }

    @Test
    void givenAMonthlyCourseInstallment_whenBuildingTheRequest_thenTheReasonIsTheMonthlyRun() {
        assertThat(InvoiceIssuingRequestFactory.createCourseEnrollmentRequest(ENROLLMENT, null, installment(false)).issuingReason())
                .isEqualTo(InvoiceIssuingReason.COURSE_MONTHLY_RUN);
    }

    @Test
    @Tag("D-581")
    void givenACourseThatHasNotStarted_whenBuildingTheAdmissionRequest_thenThePeriodIsTheStartMonth() {
        assertThat(InvoiceIssuingRequestFactory.createCourseAdmissionRequest(1L, 3L, 4L, LocalDate.of(2031, 8, 15), LocalDate.of(2031, 5, 10)).period())
                .isEqualTo(YearMonth.of(2031, 8));
    }

    @Test
    @Tag("D-581")
    void givenACourseThatAlreadyStarted_whenBuildingTheAdmissionRequest_thenThePeriodIsTheCurrentMonth() {
        assertThat(InvoiceIssuingRequestFactory.createCourseAdmissionRequest(1L, 3L, 4L, LocalDate.of(2031, 3, 1), LocalDate.of(2031, 5, 10)).period())
                .isEqualTo(YearMonth.of(2031, 5));
    }

    @Test
    void givenAnUpfrontCourseInstallment_whenBuildingTheRequest_thenTheReasonIsTheUpfrontRun() {
        assertThat(InvoiceIssuingRequestFactory.createCourseEnrollmentRequest(ENROLLMENT, null, installment(true)).issuingReason())
                .isEqualTo(InvoiceIssuingReason.COURSE_UPFRONT_RUN);
    }
}
