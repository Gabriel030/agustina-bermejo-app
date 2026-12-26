package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;

public interface GetSyllabusVersionUseCase {
    SyllabusVersionResponse getSyllabusVersion(GetSyllabusVersionCommand command);
}
