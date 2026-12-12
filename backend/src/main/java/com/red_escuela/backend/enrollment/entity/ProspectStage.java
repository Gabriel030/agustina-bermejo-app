package com.red_escuela.backend.enrollment.entity;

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

    public boolean isSelectableByStaff() {
        return this != ENROLLED && this != LOST;
    }
}
