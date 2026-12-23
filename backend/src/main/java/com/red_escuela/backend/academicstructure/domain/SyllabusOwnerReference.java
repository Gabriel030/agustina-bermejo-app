package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.academicstructure.entity.SyllabusOriginKind;

public record SyllabusOwnerReference(SyllabusOriginKind kind, Long id) {

    public static SyllabusOwnerReference of(SyllabusOriginKind kind, Long id) {
        return new SyllabusOwnerReference(kind, id);
    }

    public String describe() {
        String label = kind == SyllabusOriginKind.SUBJECT ? "La materia " : "El módulo de curso ";
        return label + id;
    }
}
