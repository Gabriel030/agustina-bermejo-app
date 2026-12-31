package com.red_escuela.backend.attendance.usecase.cover;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import java.time.LocalDate;
import java.time.LocalTime;

public record RecordCoveringTeacherAttendanceCommand(CoveringSectionKind kind, Long sectionId, LocalDate classDate, Long instructorId,
        TeacherAttendanceStatus status, LocalTime arrivalTime, String justificationReason) {
}
