package com.red_escuela.backend.academicstructure.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TeachingSectionSlotResponse(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, String classroomName) {
}
