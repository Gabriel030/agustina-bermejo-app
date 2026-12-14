package com.red_escuela.backend.academicstructure.api;

import org.springframework.modulith.NamedInterface;

import java.time.LocalDate;
import java.util.Set;

@NamedInterface("api")
public record IntermediateTitleView(Long id, Long planId, String name, LocalDate validFrom, LocalDate validTo,
                                    Integer minCredits, String resolution, Set<Long> programSubjectIds) {
}
