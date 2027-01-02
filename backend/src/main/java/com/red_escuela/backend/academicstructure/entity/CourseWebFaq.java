package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record CourseWebFaq(
        @Column(name = "question", nullable = false, length = 200) String question,
        @Column(name = "answer", nullable = false, length = 1000) String answer) {
}
