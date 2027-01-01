package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.CourseWithdrawalRequestResponse;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequest;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequestStatus;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseWithdrawalRequestRepository;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CourseWithdrawalRequestReader {

    private static final List<CourseWithdrawalRequestStatus> RESOLVED = List.of(
            CourseWithdrawalRequestStatus.CONFIRMED, CourseWithdrawalRequestStatus.REJECTED, CourseWithdrawalRequestStatus.CANCELLED);

    private final CourseWithdrawalRequestRepository requestRepository;
    private final CourseEnrollmentRepository enrollmentRepository;

    public CourseWithdrawalRequestReader(CourseWithdrawalRequestRepository requestRepository,
            CourseEnrollmentRepository enrollmentRepository) {
        this.requestRepository = requestRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseWithdrawalRequestResponse> pending(Long courseId) {
        return responses(requestRepository.findPending(courseId));
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseWithdrawalRequestResponse> resolved(int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), PageResponse.MAX_SIZE));
        Page<CourseWithdrawalRequest> found = requestRepository.findResolved(RESOLVED, pageable);
        return new PageResponse<>(responses(found.getContent()), pageable.getPageNumber(), pageable.getPageSize(),
                found.getTotalElements());
    }

    private List<CourseWithdrawalRequestResponse> responses(List<CourseWithdrawalRequest> requests) {
        Map<Long, Long> waiting = waitingByEdition(requests.stream()
                .map(CourseWithdrawalRequestReader::editionIdOf).filter(Objects::nonNull).distinct().toList());
        return requests.stream()
                .map(request -> CourseWithdrawalRequestResponse.from(request,
                        waiting.getOrDefault(editionIdOf(request), 0L)))
                .toList();
    }

    private static Long editionIdOf(CourseWithdrawalRequest request) {
        return request.getCourseEnrollment().getAcademicOfferingCycleId();
    }

    private Map<Long, Long> waitingByEdition(List<Long> editionIds) {
        Map<Long, Long> totals = new HashMap<>();
        if (!editionIds.isEmpty()) {
            enrollmentRepository.countByEditionIds(editionIds, List.of(EnrollmentStatus.WAITLISTED))
                    .forEach(row -> totals.put(row.getTargetId(), row.getTotal()));
        }
        return totals;
    }
}
