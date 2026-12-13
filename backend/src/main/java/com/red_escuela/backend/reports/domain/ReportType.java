package com.red_escuela.backend.reports.domain;

import java.util.Arrays;
import java.util.List;

public enum ReportType {
    REGULAR_STUDENTS_NOT_ATTENDING(ReportCategory.STUDENTS, "Alumnos regulares que no están cursando materias", false),
    SCHOLARSHIP_HISTORY(ReportCategory.STUDENTS, "Historial de becas", false),
    FEDERAL_TITLES_SYSTEM(ReportCategory.STUDENTS, "Información para el Sistema Federal de Títulos", false),
    APPROVED_SUBJECTS(ReportCategory.STUDENTS, "Materias aprobadas", false),
    NEXT_CYCLE_SUBJECTS(ReportCategory.STUDENTS, "Materias del ciclo siguiente", false),
    CURRENT_SUBJECTS(ReportCategory.STUDENTS, "Materias en curso actual", false),
    CURRENT_SUBJECTS_WITH_GRADES(ReportCategory.STUDENTS, "Materias en curso actual con calificaciones", false),
    CYCLE_SUBJECTS_BY_STUDENT(ReportCategory.STUDENTS, "Materias que están cursando los alumnos en el ciclo actual", false),
    STATUS_MATRIX(ReportCategory.STUDENTS, "Matriz de estados por materia", false),
    STUDENT_ROSTER(ReportCategory.STUDENTS, "Nómina de alumnos", false),
    COUNT_BY_PROGRAM(ReportCategory.STATISTICS, "Cantidad de alumnos por carrera", false),
    COUNT_BY_PROGRAM_YEAR(ReportCategory.STATISTICS, "Cantidad de alumnos por carrera y año", false),
    COUNT_BY_PROGRAM_YEAR_GENDER(ReportCategory.STATISTICS, "Cantidad de alumnos por carrera, año y sexo", false),
    COUNT_BY_PROGRAM_GENDER(ReportCategory.STATISTICS, "Cantidad de alumnos por carrera y sexo", false),
    COUNT_BY_AGE_GENDER(ReportCategory.STATISTICS, "Cantidad de alumnos por edad y sexo", false),
    COUNT_BY_NATIONALITY(ReportCategory.STATISTICS, "Cantidad de alumnos por nacionalidad", false),
    COUNT_BY_PROGRAM_YEAR_SHIFT_SECTION(ReportCategory.STATISTICS, "Cantidad de alumnos por carrera, año, turno y comisión", false),
    COUNT_BY_SECTION_GENDER(ReportCategory.STATISTICS, "Cantidad de alumnos por comisión y sexo", false),
    COUNT_BY_SUBJECT_GENDER(ReportCategory.STATISTICS, "Cantidad de alumnos por materia y sexo", false),
    SUBJECTS_PER_STUDENT_COUNT(ReportCategory.STATISTICS, "Cantidad de materias que cursan los alumnos", false),
    ATTENDANCE_SHEET(ReportCategory.ABSENCES, "Planilla de asistencia", false),
    ABSENCE_COUNT(ReportCategory.ABSENCES, "Cantidad de inasistencias", false),
    INSTRUCTOR_ABSENCE_COUNT(ReportCategory.ABSENCES, "Cantidad de inasistencias de docentes", false),
    GRADUATES(ReportCategory.ACADEMIC_STANDING, "Egresados", false),
    AVERAGES(ReportCategory.ACADEMIC_STANDING, "Promedios", false),
    STANDING_BY_SUBJECT(ReportCategory.ACADEMIC_STANDING, "Situación académica por materia", false);

    private final ReportCategory category;
    private final String label;
    private final boolean available;

    ReportType(ReportCategory category, String label, boolean available) {
        this.category = category;
        this.label = label;
        this.available = available;
    }

    public ReportCategory category() {
        return category;
    }

    public String label() {
        return label;
    }

    public boolean available() {
        return available;
    }

    public static List<ReportType> ofCategory(ReportCategory category) {
        return Arrays.stream(values()).filter(type -> type.category == category).toList();
    }
}
