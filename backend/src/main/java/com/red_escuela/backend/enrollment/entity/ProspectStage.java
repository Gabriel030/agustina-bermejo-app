package com.red_escuela.backend.enrollment.entity;

import java.util.EnumSet;
import java.util.Set;
import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum ProspectStage {
    NEW,
    CONTACTED,
    MEETING,
    DOCUMENTATION,
    APPLICATION_SUBMITTED,
    ENROLLED,
    LOST;

    public static final Set<ProspectStage> KEPT_AFTER_CONFIRMATION = EnumSet.of(APPLICATION_SUBMITTED, ENROLLED);

    public boolean isSelectableByStaff() {
        return this != ENROLLED;
    }
}
