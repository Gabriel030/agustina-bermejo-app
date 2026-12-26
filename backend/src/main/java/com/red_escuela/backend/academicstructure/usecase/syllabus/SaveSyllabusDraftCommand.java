package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;

public record SaveSyllabusDraftCommand(SyllabusOwnerReference reference, SyllabusContent content) {
}
