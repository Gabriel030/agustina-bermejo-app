package com.red_escuela.backend.billing.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.billing.invoice.service.CourseAdmissionInvoiceIssuer;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoiceView;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BillingCourseAdmissionInvoiceAdapterTest {

    private static final LocalDate COURSE_START = LocalDate.of(2031, 8, 15);

    private final CourseAdmissionInvoiceIssuer issuer = mock(CourseAdmissionInvoiceIssuer.class);
    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final BillingCourseAdmissionInvoiceAdapter adapter = new BillingCourseAdmissionInvoiceAdapter(issuer, billingMode);

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"OFF", "MIRROR"})
    @Tag("D-546")
    void issuesNoInvoiceOutsideFullBilling(BillingMode mode) {
        when(billingMode.currentMode()).thenReturn(mode);

        CourseAdmissionInvoiceView view = adapter.issueCourseAdmissionInvoice(1L, 2L, 3L, COURSE_START);

        assertThat(view.invoiceId()).isNull();
        assertThat(view.payable()).isFalse();
        verifyNoInteractions(issuer);
    }

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"OFF", "MIRROR"})
    @Tag("D-583")
    void aLateEntryIsNotChargedTheElapsedMonthsOutsideFullBilling(BillingMode mode) {
        when(billingMode.currentMode()).thenReturn(mode);

        assertThat(adapter.issueCourseAdmissionInvoices(1L, 2L, 3L, COURSE_START, 6)).isEmpty();
        verifyNoInteractions(issuer);
    }

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"MIRROR", "FULL"})
    void delegatesToTheIssuerWhenBillingIsFullAndLinksExistingInvoicesInMirror(BillingMode mode) {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);
        CourseAdmissionInvoiceView issued = new CourseAdmissionInvoiceView(9L, true);
        when(issuer.issueCourseAdmissionInvoice(1L, 2L, 3L, COURSE_START)).thenReturn(issued);

        assertThat(adapter.issueCourseAdmissionInvoice(1L, 2L, 3L, COURSE_START)).isSameAs(issued);
        when(billingMode.currentMode()).thenReturn(mode);
        adapter.assignInvoiceToCourseEnrollment(9L, 4L);

        verify(issuer).assignInvoiceToCourseEnrollment(9L, 4L);
    }
}
