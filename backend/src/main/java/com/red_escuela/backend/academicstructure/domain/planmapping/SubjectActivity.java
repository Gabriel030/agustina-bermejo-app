package com.red_escuela.backend.academicstructure.domain.planmapping;

public record SubjectActivity(int approvedStudents, int regularOrAttendingStudents) {

    public static final SubjectActivity NONE = new SubjectActivity(0, 0);

    public boolean hasStudents() {
        return approvedStudents > 0 || regularOrAttendingStudents > 0;
    }
}
