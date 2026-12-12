package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;

public record ListClassBookCommand(ClassBookSectionKind kind, Long sectionId, Long instructorIdIfDocente, int page, int size) {
}
