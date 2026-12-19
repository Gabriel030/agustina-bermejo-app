package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public record ClassBookEntryResponse(
        Long classSessionId, LocalDate classDate, LocalTime startTime, LocalTime endTime, String classroom, String instructorName,
        String status, String topic, String observations, boolean withoutTopic, boolean canceled) {

    public static ClassBookEntryResponse from(ClassSession session) {
        var person = session.getCreatedBy().getPerson();
        return new ClassBookEntryResponse(
                session.getId(), session.getClassDate(), session.getStartTime(), session.getEndTime(), session.getClassroom(),
                person.getName() + " " + person.getLastname(), session.getStatus().name(),
                session.getTopic(), session.getObservations(),
                session.getTopic() == null || session.getTopic().isBlank(),
                session.getStatus() == ClassSessionStatus.CANCELED);
    }
}
