package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PlanMappingFacts(Map<Long, PlanSubjectEntry> fromEntries, Map<Long, PlanSubjectEntry> toEntries,
                               List<PlanMappingRow> rows, Map<Long, Integer> approvalsBySubject, PlanCredits toPlanCredits) {

    public static PlanMappingFacts of(Collection<PlanSubjectEntry> fromEntries, Collection<PlanSubjectEntry> toEntries,
                                      List<PlanMappingRow> rows, Map<Long, Integer> approvalsBySubject,
                                      PlanCredits toPlanCredits) {
        return new PlanMappingFacts(bySubject(fromEntries), bySubject(toEntries), List.copyOf(rows),
                Map.copyOf(approvalsBySubject), toPlanCredits);
    }

    public int approvalsOf(Long subjectId) {
        return approvalsBySubject.getOrDefault(subjectId, 0);
    }

    public String nameOf(Long subjectId) {
        PlanSubjectEntry entry = toEntries.getOrDefault(subjectId, fromEntries.get(subjectId));
        return entry == null ? "materia " + subjectId : entry.subjectName();
    }

    private static Map<Long, PlanSubjectEntry> bySubject(Collection<PlanSubjectEntry> entries) {
        Map<Long, PlanSubjectEntry> bySubject = new LinkedHashMap<>();
        entries.forEach(entry -> bySubject.putIfAbsent(entry.subjectId(), entry));
        return bySubject;
    }
}
