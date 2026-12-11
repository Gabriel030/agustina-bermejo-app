package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.api.StudentCohortPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class StudentCohortLookup implements StudentCohortPort {

    private final ProgramEnrollmentRepository programEnrollmentRepository;

    public StudentCohortLookup(ProgramEnrollmentRepository programEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
    }

    @Override
    public Map<Long, List<String>> cohortCodesByStudent(Collection<Long> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<String>> codes = new LinkedHashMap<>();
        for (Object[] row : programEnrollmentRepository.findCohortCodesByStudentIds(studentIds, ProgramEnrollmentStatus.WITHDRAWN)) {
            List<String> studentCodes = codes.computeIfAbsent((Long) row[0], id -> new ArrayList<>());
            String code = (String) row[1];
            if (!studentCodes.contains(code)) {
                studentCodes.add(code);
            }
        }
        return codes;
    }

    @Override
    public Set<Long> studentIdsWithCohortCode(String code) {
        return new HashSet<>(programEnrollmentRepository.findStudentIdsByCohortCode(code, ProgramEnrollmentStatus.WITHDRAWN));
    }

    @Override
    public Set<Long> studentIdsWithoutCohort() {
        return new HashSet<>(programEnrollmentRepository.findStudentIdsWithoutCohort(ProgramEnrollmentStatus.WITHDRAWN));
    }

    @Override
    public List<String> allCohortCodes() {
        return programEnrollmentRepository.findCohortCodesInUse(ProgramEnrollmentStatus.WITHDRAWN);
    }
}
