package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.WithdrawEnrollmentRequest;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequest;
import com.red_escuela.backend.enrollment.exception.CourseWithdrawalRequestAlreadyResolvedException;
import com.red_escuela.backend.enrollment.exception.CourseWithdrawalRequestNotFoundException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseWithdrawalRequestRepository;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class CourseWithdrawalRequestDecisionTransaction {

    private final CourseWithdrawalRequestRepository requestRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseEnrollmentService courseEnrollmentService;
    private final StaffEnrollmentChangeAuditor auditor;
    private final StaffPersonResolver staffPersonResolver;
    private final Clock clock;

    public CourseWithdrawalRequestDecisionTransaction(CourseWithdrawalRequestRepository requestRepository,
            CourseEnrollmentRepository enrollmentRepository, CourseEnrollmentService courseEnrollmentService,
            StaffEnrollmentChangeAuditor auditor, StaffPersonResolver staffPersonResolver, Clock clock) {
        this.requestRepository = requestRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseEnrollmentService = courseEnrollmentService;
        this.auditor = auditor;
        this.staffPersonResolver = staffPersonResolver;
        this.clock = clock;
    }

    @Transactional
    public void confirm(Long requestId, WithdrawEnrollmentRequest withdrawal) {
        Long courseEnrollmentId = lockPending(requestId).getCourseEnrollment().getId();
        Long personId = staffPersonResolver.currentStaffPersonId();
        EnrollmentWithdrawal change = EnrollmentWithdrawal.voluntaryRegisteredBy(
                withdrawal.effectiveDate(), personId, withdrawal.reason());
        auditor.withdrawAndRecord(AuditEntityType.COURSE_ENROLLMENT, courseEnrollmentId, withdrawal.reason(),
                () -> courseEnrollmentService.withdraw(courseEnrollmentId, change));
    }

    @Transactional
    public void reject(Long requestId, String reason) {
        lockPending(requestId).reject(reason, staffPersonResolver.currentStaffPersonId(), LocalDateTime.now(clock));
    }

    private CourseWithdrawalRequest lockPending(Long requestId) {
        Long courseEnrollmentId = requestRepository.findEnrollmentId(requestId)
                .orElseThrow(() -> new CourseWithdrawalRequestNotFoundException(requestId));
        enrollmentRepository.findByIdForUpdate(courseEnrollmentId)
                .orElseThrow(() -> new CourseWithdrawalRequestNotFoundException(requestId));
        CourseWithdrawalRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new CourseWithdrawalRequestNotFoundException(requestId));
        if (!request.isPending()) {
            throw new CourseWithdrawalRequestAlreadyResolvedException(requestId);
        }
        return request;
    }
}
