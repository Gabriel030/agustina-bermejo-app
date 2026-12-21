package com.red_escuela.backend.academicstructure.domain.planmapping;

import com.red_escuela.backend.academicstructure.api.SubjectStudentActivity;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PlanMappingFacts(Map<Long, PlanSubjectEntry> fromEntries, Map<Long, PlanSubjectEntry> toEntries,
                               List<PlanMappingRow> rows, Map<Long, SubjectStudentActivity> activityBySubject,
                               PlanCredits toPlanCredits) {

    public static PlanMappingFacts of(Collection<PlanSubjectEntry> fromEntries, Collection<PlanSubjectEntry> toEntries,
                                      List<PlanMappingRow> rows, Map<Long, SubjectStudentActivity> activityBySubject,
                                      PlanCredits toPlanCredits) {
        return new PlanMappingFacts(bySubject(fromEntries), bySubject(toEntries), List.copyOf(rows),
                Map.copyOf(activityBySubject), toPlanCredits);
    }

    public int approvalsOf(Long subjectId) {
        return activityOf(subjectId).approvedStudents();
    }

    public int regularStudentsOf(Long subjectId) {
        return activityOf(subjectId).regularOrAttendingStudents();
    }

    public boolean hasStudentsIn(Long subjectId) {
        return activityOf(subjectId).hasStudents();
    }

    private SubjectStudentActivity activityOf(Long subjectId) {
        return activityBySubject.getOrDefault(subjectId, SubjectStudentActivity.NONE);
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
