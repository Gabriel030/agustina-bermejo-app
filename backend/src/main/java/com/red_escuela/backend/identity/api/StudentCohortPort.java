package com.red_escuela.backend.identity.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface StudentCohortPort {
    Map<Long, List<String>> cohortCodesByStudent(Collection<Long> studentIds);

    Set<Long> studentIdsWithCohortCode(String code);

    Set<Long> studentIdsWithoutCohort();

    List<String> allCohortCodes();
}
