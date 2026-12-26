package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.api.StudentCareerPort;
import com.red_escuela.backend.identity.api.StudentProgramEnrollmentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class StudentCareerLookup implements StudentCareerPort {

    private final ProgramEnrollmentRepository programEnrollmentRepository;

    public StudentCareerLookup(ProgramEnrollmentRepository programEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
    }

    @Override
    public Map<Long, List<String>> careerNamesByStudent(Collection<Long> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<String>> names = new LinkedHashMap<>();
        for (Object[] row : programEnrollmentRepository.findProgramNamesByStudentIds(studentIds, ProgramEnrollmentStatus.WITHDRAWN)) {
            List<String> studentNames = names.computeIfAbsent((Long) row[0], id -> new ArrayList<>());
            String name = (String) row[1];
            if (!studentNames.contains(name)) {
                studentNames.add(name);
            }
        }
        return names;
    }

    @Override
    public Set<Long> studentIdsWithCareerName(String name) {
        return new HashSet<>(programEnrollmentRepository.findStudentIdsByProgramName(name, ProgramEnrollmentStatus.WITHDRAWN));
    }

    @Override
    public Set<Long> studentIdsWithProgramEnrollment(Long programId, StudentProgramEnrollmentStatus status) {
        List<ProgramEnrollmentStatus> statuses = status == null
                ? Arrays.stream(ProgramEnrollmentStatus.values()).filter(each -> each != ProgramEnrollmentStatus.WITHDRAWN).toList()
                : List.of(ProgramEnrollmentStatus.valueOf(status.name()));
        if (programId == null) {
            return new HashSet<>(programEnrollmentRepository.findStudentIdsByStatusIn(statuses));
        }
        return new HashSet<>(programEnrollmentRepository.findStudentIdsByProgramIdAndStatusIn(programId, statuses));
    }

    @Override
    public List<String> allCareerNames() {
        return programEnrollmentRepository.findProgramNamesInUse(ProgramEnrollmentStatus.WITHDRAWN);
    }
}
