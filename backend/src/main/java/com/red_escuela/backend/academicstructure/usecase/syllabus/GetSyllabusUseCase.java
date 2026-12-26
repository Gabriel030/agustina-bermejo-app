package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;

public interface GetSyllabusUseCase {
    SyllabusViewResponse getSyllabus(SyllabusOwnerReference reference);
}
