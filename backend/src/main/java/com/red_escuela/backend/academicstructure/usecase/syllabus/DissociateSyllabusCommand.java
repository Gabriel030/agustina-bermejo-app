package com.red_escuela.backend.academicstructure.usecase.syllabus;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;

public record DissociateSyllabusCommand(SyllabusOwnerReference reference, boolean copyCurrent) {
}
