package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.entity.TeacherAttendance;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record TeacherAttendanceResponse(
        Long classSessionId, Long instructorId, String instructorName, String status, LocalTime arrivalTime,
        String justificationReason, LocalDateTime recordedAt, LocalDateTime updatedAt) {

    public static TeacherAttendanceResponse from(TeacherAttendance attendance) {
        var person = attendance.getInstructor().getPerson();
        return new TeacherAttendanceResponse(
                attendance.getClassSession().getId(), attendance.getInstructor().getId(),
                person.getName() + " " + person.getLastname(), attendance.getStatus().name(),
                attendance.getArrivalTime(), attendance.getJustificationReason(),
                attendance.getRecordedAt(), attendance.getUpdatedAt());
    }
}
