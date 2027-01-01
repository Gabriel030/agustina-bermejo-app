package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusPort;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusView;
import com.red_escuela.backend.enrollment.dto.CourseEnrollmentApplicationResponse;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import com.red_escuela.backend.identity.entity.Student;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CourseEnrollmentApplicationListMineTest {

    private static final Long STUDENT_ID = 7L;

    private final CourseEnrollmentApplicationRepository applicationRepository = mock(CourseEnrollmentApplicationRepository.class);
    private final CourseReceiptStatusPort receiptStatusPort = mock(CourseReceiptStatusPort.class);
    private final CourseEnrollmentApplicationService service = new CourseEnrollmentApplicationService(
            null, null, null, applicationRepository, null, null, receiptStatusPort, null, null, null, null, null);

    private CourseEnrollmentApplication application(Long id, Long receiptId) {
        Student student = new Student();
        student.setId(STUDENT_ID);
        Course course = new Course();
        course.setId(100L + id);
        course.setName("Curso " + id);
        CourseEnrollmentApplication application = new CourseEnrollmentApplication();
        application.setId(id);
        application.setStudent(student);
        application.setCourse(course);
        application.setPaymentReceiptId(receiptId);
        return application;
    }

    @Test
    void listMineAttachesEachReceiptStatusFromASingleBatchLookup() {
        List<CourseEnrollmentApplication> applications = List.of(
                application(4L, 40L), application(3L, 30L), application(2L, 20L), application(1L, null));
        when(applicationRepository.findByStudentIdOrderByIdDesc(STUDENT_ID)).thenReturn(applications);
        when(receiptStatusPort.findByReceiptIds(any())).thenReturn(Map.of(
                40L, new CourseReceiptStatusView("REJECTED", "Comprobante ilegible"),
                30L, new CourseReceiptStatusView("PENDING_REVIEW", null),
                20L, new CourseReceiptStatusView("APPROVED", null)));

        List<CourseEnrollmentApplicationResponse> responses = service.listMine(STUDENT_ID).stream()
                .map(CourseEnrollmentApplicationResponse::from).toList();

        assertThat(responses).extracting(CourseEnrollmentApplicationResponse::id).containsExactly(4L, 3L, 2L, 1L);
        assertThat(responses).extracting(CourseEnrollmentApplicationResponse::paymentStatus)
                .containsExactly("REJECTED", "PENDING_REVIEW", "APPROVED", "APPROVED");
        assertThat(responses).extracting(CourseEnrollmentApplicationResponse::rejectionReason)
                .containsExactly("Comprobante ilegible", null, null, null);
        verify(receiptStatusPort).findByReceiptIds(List.of(40L, 30L, 20L));
    }

    @Test
    void applicationWhoseReceiptIsMissingFromTheLookupKeepsTheDefaultApprovedStatus() {
        when(applicationRepository.findByStudentIdOrderByIdDesc(STUDENT_ID)).thenReturn(List.of(application(1L, 10L)));
        when(receiptStatusPort.findByReceiptIds(any())).thenReturn(Map.of());

        CourseEnrollmentApplicationResponse response = CourseEnrollmentApplicationResponse.from(service.listMine(STUDENT_ID).get(0));

        assertThat(response.paymentStatus()).isEqualTo("APPROVED");
        assertThat(response.rejectionReason()).isNull();
    }
}
