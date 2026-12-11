package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public interface SectionHeadcountPort {

    SectionHeadcount countHeadcount(SectionKind kind, Long sectionId);
}
