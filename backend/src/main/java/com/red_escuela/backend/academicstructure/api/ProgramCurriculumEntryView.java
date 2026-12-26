package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public record ProgramCurriculumEntryView(Long programSubjectId, Long subjectId, String subjectCode, String subjectName,
                                         int credits, Integer curricularYear, CurricularTerm curricularTerm,
                                         ProgramSubjectCategory category, Long electiveGroupId,
                                         boolean excludedFromGraduation, boolean excludedFromAverage) {

    public ProgramCurriculumEntryView(Long programSubjectId, Long subjectId, String subjectCode, String subjectName,
                                      int credits, Integer curricularYear, CurricularTerm curricularTerm,
                                      ProgramSubjectCategory category, Long electiveGroupId) {
        this(programSubjectId, subjectId, subjectCode, subjectName, credits, curricularYear, curricularTerm, category,
                electiveGroupId, false, false);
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
