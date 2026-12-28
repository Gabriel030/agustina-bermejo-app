package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;

public interface DissociateSyllabusUseCase {
    SyllabusViewResponse dissociateSyllabus(DissociateSyllabusCommand command);
}
