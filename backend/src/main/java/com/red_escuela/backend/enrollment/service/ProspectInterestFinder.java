package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.repository.ProspectInterestRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProspectInterestFinder {

    private final ProgramEnrollmentApplicationRepository applicationRepository;

    public ProspectInterestFinder(ProgramEnrollmentApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    public Optional<ProspectInterest> find(Long studentId) {
        return Optional.ofNullable(findByStudentIds(List.of(studentId)).get(studentId));
    }

    public Map<Long, ProspectInterest> findByStudentIds(Collection<Long> studentIds) {
        Map<Long, ProspectInterest> interests = new HashMap<>();
        if (studentIds.isEmpty()) {
            return interests;
        }
        for (ProspectInterestRow row : applicationRepository.findInterestRowsNewestFirst(studentIds)) {
            interests.putIfAbsent(row.getStudentId(), new ProspectInterest(row.getProgramId(), row.getProgramCohortId()));
        }
        return interests;
    }
}
