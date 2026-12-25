package com.red_escuela.backend.academicstructure.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum PrerequisiteMoment {
    COURSE,
    EXAM,
    PROMOTION
}
