package com.red_escuela.backend.evaluation.dto;

import java.time.DayOfWeek;

public record TeacherSectionSlotResponse(DayOfWeek dayOfWeek, String startTime, String endTime, String classroomName) {
}
