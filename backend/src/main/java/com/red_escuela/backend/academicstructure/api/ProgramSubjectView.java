package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public record ProgramSubjectView(Long id, Long subjectId, String subjectName, Integer credits,
                                 Integer curricularYear, CurricularTerm curricularTerm, Long electiveGroupId,
                                 boolean excludedFromGraduation, boolean excludedFromAverage) {

    public ProgramSubjectView(Long id, Long subjectId, String subjectName, Integer credits,
                              Integer curricularYear, CurricularTerm curricularTerm, Long electiveGroupId) {
        this(id, subjectId, subjectName, credits, curricularYear, curricularTerm, electiveGroupId, false, false);
    }

    public boolean isElective() {
        return electiveGroupId != null;
    }

    public boolean countsTowardGraduation() {
        return !excludedFromGraduation;
    }

    public boolean countsInAverage() {
        return !excludedFromAverage;
    }
}
