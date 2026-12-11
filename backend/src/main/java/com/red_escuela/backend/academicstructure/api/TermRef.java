package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.TermType;
import org.springframework.modulith.NamedInterface;

import java.time.LocalDateTime;

@NamedInterface("api")
public record TermRef(Long id, TermType type, LocalDateTime startDate, LocalDateTime endDate,
                      LocalDateTime enrollmentStart, LocalDateTime enrollmentEnd) {
}
