package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CourseEnrollmentAdmissionPaymentListenerTest {

    private final CourseEnrollmentApplicationRepository applicationRepository = mock(CourseEnrollmentApplicationRepository.class);
    private final CourseEnrollmentService courseEnrollmentService = mock(CourseEnrollmentService.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final CourseAdmissionInvoicePort invoicePort = mock(CourseAdmissionInvoicePort.class);
    private final CourseEnrollmentAdmissionPaymentListener listener = new CourseEnrollmentAdmissionPaymentListener(applicationRepository,
            courseEnrollmentService, eventPublisher, new ObjectMapper(), invoicePort);

    @Test
    @Tag("D-583")
    void aLateEntryIsNotEnrolledWhileOneOfItsMonthsIsStillUnpaid() {
        CourseEnrollmentApplication application = new CourseEnrollmentApplication();
        application.getAdmissionInvoiceIds().addAll(List.of(1L, 2L, 3L));
        application.setInvoiceId(3L);
        when(applicationRepository.findLockedPendingByInvoiceId(2L)).thenReturn(List.of(application));
        when(invoicePort.areCourseAdmissionInvoicesSettled(List.of(1L, 2L, 3L))).thenReturn(false);

        listener.confirmCourseEnrollmentOfPaidAdmission(AdmissionInvoicePaidEvent.paidFor(2L));

        verifyNoInteractions(courseEnrollmentService, eventPublisher);
        verify(applicationRepository, never()).save(application);
    }
}
