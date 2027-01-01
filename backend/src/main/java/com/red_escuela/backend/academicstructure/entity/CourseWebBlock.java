package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public record CourseWebBlock(
        @Enumerated(EnumType.STRING) @Column(name = "section_key", nullable = false, length = 40) CourseWebBlockKey key,
        @Column(name = "visible", nullable = false) boolean visible) {
}
