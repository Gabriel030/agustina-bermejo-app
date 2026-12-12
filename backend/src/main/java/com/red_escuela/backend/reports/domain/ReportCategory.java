package com.red_escuela.backend.reports.domain;

public enum ReportCategory {
    STUDENTS("Alumnos"),
    STATISTICS("Estadísticas / Cantidades"),
    ABSENCES("Inasistencias"),
    ACADEMIC_STANDING("Situación académica");

    private final String label;

    ReportCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
