package com.red_escuela.backend.academicstructure.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public record EvaluationSchemeShape(int examCount, int courseworkCount, boolean hasFinal) {
}
