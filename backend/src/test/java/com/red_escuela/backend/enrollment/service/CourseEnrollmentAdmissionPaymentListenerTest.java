package com.red_escuela.backend.enrollment.service;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.assertj.core.api.Assertions.assertThat;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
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

    @Test
    @Tag("D-584")
    void thePaidEnrollmentKeepsThePriceAgreedAtTheRequestAndAWaitlistedOneFixesNone() {
        assertThat(confirmAfterPayment(EnrollmentStatus.ENROLLED).getAgreedPriceVersionId()).isEqualTo(44L);
        assertThat(confirmAfterPayment(EnrollmentStatus.WAITLISTED).getAgreedPriceVersionId()).isNull();
    }

    private CourseEnrollment confirmAfterPayment(EnrollmentStatus status) {
        Student student = new Student();
        student.setId(7L);
        Course course = new Course();
        course.setId(5L);
        CourseEnrollmentApplication application = new CourseEnrollmentApplication();
        application.setStudent(student);
        application.setCourse(course);
        application.setInvoiceId(1L);
        application.setAgreedPriceVersionId(44L);
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStatus(status);
        when(applicationRepository.findLockedPendingByInvoiceId(1L)).thenReturn(List.of(application));
        when(invoicePort.areCourseAdmissionInvoicesSettled(List.of(1L))).thenReturn(true);
        when(courseEnrollmentService.enrollSelfService(eq(7L), any())).thenReturn(enrollment);

        listener.confirmCourseEnrollmentOfPaidAdmission(AdmissionInvoicePaidEvent.paidFor(1L));

        return enrollment;
    }
}
