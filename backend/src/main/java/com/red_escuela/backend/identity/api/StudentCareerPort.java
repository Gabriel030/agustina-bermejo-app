package com.red_escuela.backend.identity.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface StudentCareerPort {
    Map<Long, List<String>> careerNamesByStudent(Collection<Long> studentIds);

    Set<Long> studentIdsWithCareerName(String name);

    Set<Long> studentIdsWithProgramEnrollment(Long programId, StudentProgramEnrollmentStatus status);

    List<String> allCareerNames();
}
