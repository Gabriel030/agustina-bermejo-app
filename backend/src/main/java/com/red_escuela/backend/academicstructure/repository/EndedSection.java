package com.red_escuela.backend.academicstructure.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record EndedSection(Long sectionId, LocalDateTime termEnd) {

    public EndedSection(Long sectionId, LocalDate editionEnd) {
        this(sectionId, editionEnd.atStartOfDay());
    }
}
