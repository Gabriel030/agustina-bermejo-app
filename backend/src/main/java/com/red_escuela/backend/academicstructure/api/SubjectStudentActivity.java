package com.red_escuela.backend.academicstructure.api;

public record SubjectStudentActivity(int approvedStudents, int regularOrAttendingStudents) {

    public static final SubjectStudentActivity NONE = new SubjectStudentActivity(0, 0);

    public boolean hasStudents() {
        return approvedStudents > 0 || regularOrAttendingStudents > 0;
    }
}
