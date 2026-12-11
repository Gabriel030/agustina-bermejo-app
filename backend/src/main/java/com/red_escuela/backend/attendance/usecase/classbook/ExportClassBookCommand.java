package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;

public record ExportClassBookCommand(ClassBookSectionKind kind, Long sectionId, Long instructorIdIfDocente, String format) {
}
