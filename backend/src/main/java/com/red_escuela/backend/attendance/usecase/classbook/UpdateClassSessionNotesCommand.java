package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;

import java.time.LocalDate;

public record UpdateClassSessionNotesCommand(
        ClassBookSectionKind kind, Long sectionId, Long instructorId, LocalDate classDate, String topic, String observations,
        String reason) {
}
