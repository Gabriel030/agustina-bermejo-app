package com.red_escuela.backend.onboarding.domain;

import java.util.Optional;

public enum SetupStepId {
    TEAM("team", "identity.read_staff"),
    HOLIDAYS("holidays", null),
    SUBJECTS("subjects", null),
    PROGRAM("program", null),
    PLAN("plan", null),
    PEOPLE("people", "identity.read_staff"),
    TERM("term", null),
    ROOMS("rooms", null),
    COHORT("cohort", null),
    CYCLE("cycle", null),
    APPROVE("approve", null),
    EVAL("eval", "evaluation.read_evaluation_settings"),
    PREC("prec", "academicstructure.manage_preceptor_assignments"),
    OPEN("open", null),
    IMPORT("import", "dataimport.read");

    private final String id;
    private final String requiredPermission;

    SetupStepId(String id, String requiredPermission) {
        this.id = id;
        this.requiredPermission = requiredPermission;
    }

    public String id() {
        return id;
    }

    public Optional<String> requiredPermission() {
        return Optional.ofNullable(requiredPermission);
    }
}
