package com.red_escuela.backend.academicstructure.domain.planmapping;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record PlanSubjectEntry(Long subjectId, String subjectName, Enum<?> subjectStatus, int credits,
                               Integer curricularYear, CurricularTerm curricularTerm, Enum<?> recurrence,
                               Enum<?> category, List<PlanPrerequisite> prerequisites,
                               List<Long> corequisiteSubjectIds, Enum<?> periodType) {

    private static final String ACTIVE = "ACTIVE";
    private static final String ANNUAL = "ANNUAL";

    public PlanSubjectEntry {
        prerequisites = List.copyOf(prerequisites);
        corequisiteSubjectIds = List.copyOf(corequisiteSubjectIds);
    }

    public boolean isActiveInCatalog() {
        return subjectStatus != null && ACTIVE.equals(subjectStatus.name());
    }

    public boolean contradictsItsPeriodType() {
        return curricularTerm == CurricularTerm.ANNUAL && periodType != null && !ANNUAL.equals(periodType.name());
    }

    public List<PlanSubjectChange> changesFrom(PlanSubjectEntry previous) {
        List<PlanSubjectChange> changes = new ArrayList<>();
        addIfDifferent(changes, PlanSubjectField.YEAR, previous.curricularYear, curricularYear);
        addIfDifferent(changes, PlanSubjectField.TERM, previous.curricularTerm, curricularTerm);
        addIfDifferent(changes, PlanSubjectField.RECURRENCE, previous.recurrence, recurrence);
        addIfDifferent(changes, PlanSubjectField.CREDITS, previous.credits, credits);
        addIfDifferent(changes, PlanSubjectField.CATEGORY, previous.category, category);
        return changes;
    }

    private static void addIfDifferent(List<PlanSubjectChange> changes, PlanSubjectField field, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            changes.add(new PlanSubjectChange(field, textOf(before), textOf(after)));
        }
    }

    private static String textOf(Object value) {
        return value == null ? null : value.toString();
    }
}
