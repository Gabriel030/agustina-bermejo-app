package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.CourseEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.dto.MyCourseWithdrawalRequestResponse;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequest;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequestStatus;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.exception.CourseWithdrawalAlreadyRequestedException;
import com.red_escuela.backend.enrollment.exception.CourseWithdrawalNotRequestableException;
import com.red_escuela.backend.enrollment.exception.CourseWithdrawalRequestAlreadyResolvedException;
import com.red_escuela.backend.enrollment.exception.CourseWithdrawalRequestNotFoundException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseWithdrawalRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OwnCourseWithdrawalRequestTransaction {

    private final CourseWithdrawalRequestRepository requestRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final Clock clock;

    public OwnCourseWithdrawalRequestTransaction(CourseWithdrawalRequestRepository requestRepository,
            CourseEnrollmentRepository enrollmentRepository, Clock clock) {
        this.requestRepository = requestRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MyCourseWithdrawalRequestResponse> list(Long studentId, Long courseEnrollmentId) {
        requireOwned(enrollmentRepository.findById(courseEnrollmentId)
                .orElseThrow(() -> new CourseEnrollmentNotFoundException(courseEnrollmentId)), studentId);
        return requestRepository.findByCourseEnrollmentIdOrderByRequestedAtDescIdDesc(courseEnrollmentId).stream()
                .map(MyCourseWithdrawalRequestResponse::from)
                .toList();
    }

    @Transactional
    public MyCourseWithdrawalRequestResponse request(Long studentId, Long courseEnrollmentId, String reason) {
        CourseEnrollment enrollment = lockOwned(studentId, courseEnrollmentId);
        if (enrollment.getStatus() != EnrollmentStatus.ENROLLED) {
            throw new CourseWithdrawalNotRequestableException(courseEnrollmentId);
        }
        if (requestRepository.existsByCourseEnrollmentIdAndStatus(courseEnrollmentId, CourseWithdrawalRequestStatus.PENDING)) {
            throw new CourseWithdrawalAlreadyRequestedException(courseEnrollmentId);
        }
        return MyCourseWithdrawalRequestResponse.from(requestRepository.save(
                CourseWithdrawalRequest.pending(enrollment, reason, LocalDateTime.now(clock))));
    }

    @Transactional
    public void cancel(Long studentId, Long requestId) {
        Long courseEnrollmentId = requestRepository.findEnrollmentId(requestId)
                .orElseThrow(() -> new CourseWithdrawalRequestNotFoundException(requestId));
        CourseEnrollment enrollment = enrollmentRepository.findByIdForUpdate(courseEnrollmentId)
                .orElseThrow(() -> new CourseWithdrawalRequestNotFoundException(requestId));
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw new CourseWithdrawalRequestNotFoundException(requestId);
        }
        CourseWithdrawalRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new CourseWithdrawalRequestNotFoundException(requestId));
        if (!request.isPending()) {
            throw new CourseWithdrawalRequestAlreadyResolvedException(requestId);
        }
        request.cancel(LocalDateTime.now(clock));
    }

    private CourseEnrollment lockOwned(Long studentId, Long courseEnrollmentId) {
        CourseEnrollment enrollment = enrollmentRepository.findByIdForUpdate(courseEnrollmentId)
                .orElseThrow(() -> new CourseEnrollmentNotFoundException(courseEnrollmentId));
        requireOwned(enrollment, studentId);
        return enrollment;
    }

    private void requireOwned(CourseEnrollment enrollment, Long studentId) {
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw new CourseEnrollmentNotFoundException(enrollment.getId());
        }
    }
}
