package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.dto.AdminEnrollmentBillingStatusResponse;
import com.red_escuela.backend.billing.service.InvoiceDetailLoader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeaderFinder;
import com.red_escuela.backend.identity.api.StudentExistenceChecker;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Component
public class StudentBillingOverviewReader {
    private final StudentExistenceChecker studentExistenceChecker;
    private final EnrollmentHeaderFinder enrollmentHeaderFinder;
    private final InvoiceDetailLoader invoiceDetailLoader;

    public StudentBillingOverviewReader(StudentExistenceChecker studentExistenceChecker, EnrollmentHeaderFinder enrollmentHeaderFinder,
                                        InvoiceDetailLoader invoiceDetailLoader) {
        this.studentExistenceChecker = studentExistenceChecker;
        this.enrollmentHeaderFinder = enrollmentHeaderFinder;
        this.invoiceDetailLoader = invoiceDetailLoader;
    }

    @Transactional(readOnly = true)
    public List<AdminEnrollmentBillingStatusResponse> readStudentBillingOverview(Long studentId) {
        studentExistenceChecker.requireExistingStudent(studentId);
        return Stream.concat(
                enrollmentHeaderFinder.findCourseEnrollmentHeadersByStudentId(studentId).stream()
                        .map(enrollment -> AdminEnrollmentBillingStatusResponse.ofCourse(enrollment, invoiceDetailLoader.findStandingOfCourseEnrollmentOrNull(enrollment.enrollmentId()), invoiceDetailLoader.byCourseEnrollment(enrollment.enrollmentId()))),
                enrollmentHeaderFinder.findProgramEnrollmentHeadersByStudentId(studentId).stream()
                        .map(enrollment -> AdminEnrollmentBillingStatusResponse.ofProgram(enrollment, invoiceDetailLoader.findStandingOfProgramEnrollmentOrNull(enrollment.enrollmentId()), invoiceDetailLoader.byProgramEnrollment(enrollment.enrollmentId()))))
                .toList();
    }
}
