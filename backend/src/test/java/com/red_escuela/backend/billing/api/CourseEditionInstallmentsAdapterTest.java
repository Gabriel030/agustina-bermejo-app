package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CourseEditionInstallmentsAdapterTest {

    private final CourseEnrollmentFinder enrollmentFinder = mock(CourseEnrollmentFinder.class);
    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
    private final CourseEditionInstallmentsAdapter adapter =
            new CourseEditionInstallmentsAdapter(enrollmentFinder, invoiceRepository);

    @Test
    void ignoresCancelledInvoicesOfTheEditionEnrollments() {
        when(enrollmentFinder.findIdsByEditionId(4L)).thenReturn(List.of(7L, 8L));
        when(invoiceRepository.existsForCourseEnrollments(List.of(7L, 8L), InvoicePaymentStatus.CANCELLED))
                .thenReturn(true);

        assertThat(adapter.hasIssuedInstallments(4L)).isTrue();
    }

    @Test
    void editionWithoutEnrollmentsHasNoInstallments() {
        when(enrollmentFinder.findIdsByEditionId(4L)).thenReturn(List.of());

        assertThat(adapter.hasIssuedInstallments(4L)).isFalse();
        verifyNoInteractions(invoiceRepository);
    }
}
