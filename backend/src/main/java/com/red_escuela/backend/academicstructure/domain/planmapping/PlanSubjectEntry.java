package com.red_escuela.backend.academicstructure.domain.planmapping;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.SubjectRecurrence;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import java.util.List;
import java.util.Objects;

public record PlanSubjectEntry(Long subjectId, String subjectName, SubjectStatus subjectStatus, int credits,
                               Integer curricularYear, CurricularTerm curricularTerm, SubjectRecurrence recurrence,
                               ProgramSubjectCategory category, List<PlanPrerequisite> prerequisites) {

    public PlanSubjectEntry {
        prerequisites = List.copyOf(prerequisites);
    }

    public boolean isActiveInCatalog() {
        return subjectStatus == SubjectStatus.ACTIVE;
    }

    public boolean hasSamePlacementAs(PlanSubjectEntry other) {
        return credits == other.credits
                && Objects.equals(curricularYear, other.curricularYear)
                && curricularTerm == other.curricularTerm
                && recurrence == other.recurrence
                && category == other.category;
    }
}
