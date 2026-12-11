package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.dto.TeacherHistorySectionsPageResponse;

public interface ListTeacherHistorySectionsUseCase {

    TeacherHistorySectionsPageResponse list(ListTeacherHistorySectionsCommand command);
}
