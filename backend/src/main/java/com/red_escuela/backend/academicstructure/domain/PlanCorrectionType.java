package com.red_escuela.backend.academicstructure.domain;

public enum PlanCorrectionType {
    REMOVE_PREREQUISITE(false, "se quitó una correlativa"),
    ADD_PREREQUISITE(true, "se agregó una correlativa"),
    REMOVE_COREQUISITE(false, "se quitó un requisito de cursada simultánea"),
    ADD_COREQUISITE(true, "se agregó un requisito de cursada simultánea"),
    UPDATE_SUBJECT(true, "se modificó una materia"),
    ADD_SUBJECT(true, "se agregó una materia"),
    DEACTIVATE_SUBJECT(false, "se dio de baja una materia"),
    UPDATE_ELECTIVE_RANGE(true, "se cambió el rango de un grupo electivo");

    private final boolean hardens;
    private final String summary;

    PlanCorrectionType(boolean hardens, String summary) {
        this.hardens = hardens;
        this.summary = summary;
    }

    public String summary() {
        return summary;
    }

    public boolean hardens() {
        return hardens;
    }
}
