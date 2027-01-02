package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CourseEditionSuspensionImpact;
import com.red_escuela.backend.academicstructure.api.CourseEditionSuspensionPort;
import com.red_escuela.backend.enrollment.api.CourseSuspensionBillingPort;
import com.red_escuela.backend.enrollment.api.CourseSuspensionMoney;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Component
public class CourseEditionSuspensionAdapter implements CourseEditionSuspensionPort {

    private static final List<EnrollmentStatus> WITHDRAWABLE = List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.WAITLISTED);

    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseEnrollmentApplicationRepository applicationRepository;
    private final CourseEnrollmentService courseEnrollmentService;
    private final StaffEnrollmentChangeAuditor auditor;
    private final StaffPersonResolver staffPersonResolver;
    private final CourseSuspensionBillingPort billingPort;
    private final Clock clock;

    public CourseEditionSuspensionAdapter(CourseEnrollmentRepository enrollmentRepository, CourseEnrollmentApplicationRepository applicationRepository,
                                          CourseEnrollmentService courseEnrollmentService,
                                          StaffEnrollmentChangeAuditor auditor, StaffPersonResolver staffPersonResolver,
                                          CourseSuspensionBillingPort billingPort, Clock clock) {
        this.enrollmentRepository = enrollmentRepository;
        this.applicationRepository = applicationRepository;
        this.courseEnrollmentService = courseEnrollmentService;
        this.auditor = auditor;
        this.staffPersonResolver = staffPersonResolver;
        this.billingPort = billingPort;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public CourseEditionSuspensionImpact previewSuspension(Long editionId, YearMonth lastDictatedMonth) {
        List<CourseEnrollment> enrollments = findWithdrawable(editionId);
        CourseSuspensionMoney money = billingPort.previewSettlement(idsOf(enrollments), invoiceIdsOf(findActiveApplications(editionId)), lastDictatedMonth, LocalDate.now(clock));
        int waitlisted = (int) enrollments.stream().filter(enrollment -> enrollment.getStatus() == EnrollmentStatus.WAITLISTED).count();
        return new CourseEditionSuspensionImpact(enrollments.size() - waitlisted, waitlisted, money.billingEnabled(), money.installmentsToCancel(),
                money.amountToCancel(), money.studentsWithCredit(), money.amountToCredit(), money.blockedInvoices());
    }

    @Override
    @Transactional
    public void withdrawEveryStudent(Long editionId, YearMonth lastDictatedMonth, String reason) {
        LocalDate today = LocalDate.now(clock);
        List<Long> enrollmentIds = idsOf(findWithdrawable(editionId));
        List<CourseEnrollmentApplication> applications = findActiveApplications(editionId);
        List<Long> admissionInvoiceIds = invoiceIdsOf(applications);
        EnrollmentWithdrawal change = EnrollmentWithdrawal.causedBySuspension(today, staffPersonResolver.currentStaffPersonId(), reason);
        enrollmentIds.forEach(id -> auditor.withdrawAndRecord(AuditEntityType.COURSE_ENROLLMENT, id, reason,
                () -> courseEnrollmentService.withdraw(id, change)));
        applications.forEach(CourseEnrollmentApplication::cancelIfPending);
        billingPort.settleSuspendedCourse(enrollmentIds, admissionInvoiceIds, lastDictatedMonth, today, reason);
    }

    private List<CourseEnrollment> findWithdrawable(Long editionId) {
        return enrollmentRepository.findByAcademicOfferingCycleIdAndStatusInOrderById(editionId, WITHDRAWABLE);
    }

    private List<CourseEnrollmentApplication> findActiveApplications(Long editionId) {
        return applicationRepository.findActiveByEditionIdAndStatusIn(editionId, WITHDRAWABLE);
    }

    private List<Long> invoiceIdsOf(List<CourseEnrollmentApplication> applications) {
        return applications.stream().flatMap(application -> application.coveredInvoiceIds().stream()).distinct().sorted().toList();
    }

    private List<Long> idsOf(List<CourseEnrollment> enrollments) {
        return enrollments.stream().map(CourseEnrollment::getId).toList();
    }
}
