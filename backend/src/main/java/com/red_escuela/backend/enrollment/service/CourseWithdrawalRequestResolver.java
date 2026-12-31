package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequestStatus;
import com.red_escuela.backend.enrollment.repository.CourseWithdrawalRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CourseWithdrawalRequestResolver {

    private final CourseWithdrawalRequestRepository requestRepository;
    private final Clock clock;

    public CourseWithdrawalRequestResolver(CourseWithdrawalRequestRepository requestRepository, Clock clock) {
        this.requestRepository = requestRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<LocalDate> requestDateOfPending(Long courseEnrollmentId) {
        return requestRepository.findByCourseEnrollmentIdAndStatus(courseEnrollmentId, CourseWithdrawalRequestStatus.PENDING)
                .map(request -> request.getRequestedAt().toLocalDate());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void confirmPendingOf(Long courseEnrollmentId, Long resolvedByPersonId) {
        requestRepository.findByCourseEnrollmentIdAndStatus(courseEnrollmentId, CourseWithdrawalRequestStatus.PENDING)
                .ifPresent(request -> request.confirm(resolvedByPersonId, LocalDateTime.now(clock)));
    }
}
