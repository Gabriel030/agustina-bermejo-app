package com.red_escuela.backend.enrollment.service;

import static org.assertj.core.api.Assertions.assertThat;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.academicstructure.api.CourseEditionView;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.billing.debtblock.exception.SubjectEnrollmentBlockedByDebtException;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.CourseAdmissionReceiptSubmissionPort;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusPort;
import com.red_escuela.backend.enrollment.dto.CourseTransferReceiptForm;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-553")
class CourseEnrollmentApplicationDebtBlockTest {

    private static final Long STUDENT_ID = 7L;
    private static final Long COURSE_ID = 70L;

    private final StudentFinder studentFinder = mock(StudentFinder.class);
    private final CourseCatalogFinder courseCatalogFinder = mock(CourseCatalogFinder.class);
    private final CourseEnrollmentService courseEnrollmentService = mock(CourseEnrollmentService.class);
    private final CourseEnrollmentApplicationRepository applicationRepository = mock(CourseEnrollmentApplicationRepository.class);
    private final CourseAdmissionInvoicePort invoicePort = mock(CourseAdmissionInvoicePort.class);
    private final CourseAdmissionReceiptSubmissionPort receiptSubmissionPort = mock(CourseAdmissionReceiptSubmissionPort.class);
    private final CourseReceiptStatusPort receiptStatusPort = mock(CourseReceiptStatusPort.class);
    private final DebtBlockGuardPort debtBlockGuard = mock(DebtBlockGuardPort.class);
    private final CourseAgreedPriceRecorder agreedPriceRecorder = mock(CourseAgreedPriceRecorder.class);
    private final CourseEnrollmentApplicationService service = new CourseEnrollmentApplicationService(studentFinder, courseCatalogFinder,
            courseEnrollmentService, applicationRepository, invoicePort, receiptSubmissionPort, receiptStatusPort, mock(EntityManager.class),
            new ObjectMapper(), debtBlockGuard, agreedPriceRecorder, mock(CourseSeatHolds.class));

    @BeforeEach
    void setUp() {
        Person person = new Person();
        person.setDni("30111222");
        Student student = new Student();
        student.setId(STUDENT_ID);
        student.setPerson(person);
        Course course = new Course();
        course.setId(COURSE_ID);
        when(studentFinder.requireById(STUDENT_ID)).thenReturn(student);
        when(courseCatalogFinder.findCourseEntity(COURSE_ID)).thenReturn(course);
        when(receiptStatusPort.findByReceiptIds(any())).thenReturn(Map.of());
        when(courseEnrollmentService.validateCanRequestAsStudent(any(), any(), any()))
                .thenReturn(new CourseEditionView(1L, COURSE_ID, null, true));
    }

    private CourseTransferReceiptForm receiptCovering(List<Long> olderInvoiceIds) {
        return new CourseTransferReceiptForm(null, olderInvoiceIds, null, null, "op", "origin", "holder", "bank");
    }

    @Test
    void requestIsRejectedBeforeIssuingTheInvoiceOrSubmittingTheReceiptWhenDebtBlocks() {
        doThrow(new SubjectEnrollmentBlockedByDebtException(STUDENT_ID, 2, 0)).when(debtBlockGuard)
                .verifyAllowedWhilePaying(STUDENT_ID, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL, List.of());

        assertThatThrownBy(() -> service.requestWithPayment(STUDENT_ID, new CreateCourseEnrollmentRequest(COURSE_ID, null), receiptCovering(List.of()), "key"))
                .isInstanceOf(SubjectEnrollmentBlockedByDebtException.class);

        verifyNoInteractions(invoicePort, receiptSubmissionPort);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    @Tag("D-584")
    void aRequestedEnrollmentKeepsThePriceInForceWhenItWasRequested() {
        when(courseCatalogFinder.findEditionDates(1L)).thenReturn(Optional.empty());
        when(agreedPriceRecorder.findPriceVersionIdAgreedNow(COURSE_ID, 1L)).thenReturn(44L);
        when(invoicePort.issueCourseAdmissionInvoices(STUDENT_ID, COURSE_ID, 1L, null, null)).thenReturn(List.of(new CourseAdmissionInvoiceView(900L, true)));
        when(receiptSubmissionPort.submitReceiptCoveringCourseAdmission(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(5L);
        when(applicationRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        CourseEnrollmentApplication requested = service.requestWithPayment(STUDENT_ID, new CreateCourseEnrollmentRequest(COURSE_ID, null), receiptCovering(List.of()), "key");

        assertThat(requested.getAgreedPriceVersionId()).isEqualTo(44L);
    }

    @Test
    void invoicesTheReceiptAlreadyCoversAreHandedToTheGuardBeforeIssuingTheInvoice() {
        LocalDate courseStart = LocalDate.of(2026, 8, 15);
        when(courseCatalogFinder.findEditionDates(1L)).thenReturn(Optional.of(new CourseEditionDatesView(courseStart, null)));
        when(invoicePort.issueCourseAdmissionInvoices(STUDENT_ID, COURSE_ID, 1L, courseStart, null)).thenReturn(List.of(new CourseAdmissionInvoiceView(900L, true)));
        when(receiptSubmissionPort.submitReceiptCoveringCourseAdmission(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(5L);
        when(applicationRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        service.requestWithPayment(STUDENT_ID, new CreateCourseEnrollmentRequest(COURSE_ID, null), receiptCovering(List.of(11L, 12L)), "key");

        InOrder order = inOrder(debtBlockGuard, invoicePort);
        order.verify(debtBlockGuard).verifyAllowedWhilePaying(STUDENT_ID, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL, List.of(11L, 12L));
        order.verify(invoicePort).issueCourseAdmissionInvoices(STUDENT_ID, COURSE_ID, 1L, courseStart, null);
    }
}
