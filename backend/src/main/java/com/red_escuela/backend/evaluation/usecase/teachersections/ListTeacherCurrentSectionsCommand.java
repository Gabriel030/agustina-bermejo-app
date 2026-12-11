package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.domain.TeacherCurrentSectionsFilter;

public record ListTeacherCurrentSectionsCommand(Long instructorId, TeacherCurrentSectionsFilter filter, int page, int size) {
}
