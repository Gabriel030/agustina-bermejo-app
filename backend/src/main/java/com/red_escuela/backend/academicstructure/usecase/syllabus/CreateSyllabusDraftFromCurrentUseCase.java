package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;

public interface CreateSyllabusDraftFromCurrentUseCase {
    SyllabusVersionResponse createSyllabusDraftFromCurrent(SyllabusOwnerReference reference);
}
