package com.red_escuela.backend.academicrecord.dto;

public record CalendarOwner(Long studentId, Long instructorId) {

    public static CalendarOwner nobody() {
        return new CalendarOwner(null, null);
    }

    public static CalendarOwner student(Long studentId) {
        return new CalendarOwner(studentId, null);
    }

    public static CalendarOwner instructor(Long instructorId) {
        return new CalendarOwner(null, instructorId);
    }

    public CalendarOwner withInstructor(Long instructorId) {
        return new CalendarOwner(studentId, instructorId);
    }

    public boolean isStudent() {
        return studentId != null;
    }

    public boolean isInstructor() {
        return instructorId != null;
    }

    public boolean isNobody() {
        return !isStudent() && !isInstructor();
    }
}
