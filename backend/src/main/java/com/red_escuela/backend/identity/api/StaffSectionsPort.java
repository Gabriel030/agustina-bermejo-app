package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.events.PreceptorTargetKind;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface StaffSectionsPort {
    List<StaffSectionLink> findTeachingSections(Long personId);

    Set<Long> findEndedTargetIds(PreceptorTargetKind kind, Collection<Long> targetIds);
}
