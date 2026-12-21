package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;

import java.time.LocalDate;

public record ListClassSessionRevisionsCommand(
        ClassBookSectionKind kind, Long sectionId, Long instructorIdIfDocente, LocalDate classDate) {
}
