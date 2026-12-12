package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.events.PreceptorTargetKind;

import java.util.Collection;
import java.util.Map;

public interface PreceptorCoverageStudentCountPort {
    Map<Long, Integer> countStudents(PreceptorTargetKind kind, Collection<Long> targetIds);
}
