package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public record CurriculumPlanPrecheck(PlanCredits credits, List<PrecheckWarning> warnings) {

    public CurriculumPlanPrecheck {
        warnings = List.copyOf(warnings);
    }

    public static CurriculumPlanPrecheck of(Collection<PlanSubjectEntry> entries, Collection<PlanSubjectEntry> previousEntries,
                                            PlanCredits credits) {
        Map<Long, PlanSubjectEntry> previousBySubject = previousEntries.stream()
                .collect(Collectors.toMap(PlanSubjectEntry::subjectId, Function.identity(), (first, second) -> first));
        List<PrecheckWarning> warnings = new ArrayList<>();
        entries.stream().filter(entry -> !entry.isActiveInCatalog()).map(CurriculumPlanPrecheck::inactive)
                .forEach(warnings::add);
        entries.stream().filter(PlanSubjectEntry::contradictsItsPeriodType).map(CurriculumPlanPrecheck::periodMismatch)
                .forEach(warnings::add);
        for (PlanSubjectEntry entry : entries) {
            PlanSubjectEntry previous = previousBySubject.get(entry.subjectId());
            if (previous != null) {
                warnings.addAll(fieldChanges(entry, previous));
                warnings.addAll(corequisiteChanges(entry, previous, entries, previousEntries));
            }
        }
        return new CurriculumPlanPrecheck(credits, warnings);
    }

    public boolean blocked() {
        return !credits.totalsDefined() || !credits.sufficient();
    }

    private static PrecheckWarning inactive(PlanSubjectEntry entry) {
        return new PrecheckWarning(PrecheckWarningCode.SUBJECT_NOT_ACTIVE, entry.subjectId(),
                "«" + entry.subjectName() + "» todavía no está activa en el catálogo de materias.");
    }

    private static PrecheckWarning periodMismatch(PlanSubjectEntry entry) {
        return new PrecheckWarning(PrecheckWarningCode.SUBJECT_PERIOD_MISMATCH, entry.subjectId(),
                "«" + entry.subjectName() + "» figura como anual en el plan pero su período en el catálogo no es anual.");
    }

    private static List<PrecheckWarning> fieldChanges(PlanSubjectEntry entry, PlanSubjectEntry previous) {
        return entry.changesFrom(previous).stream()
                .map(change -> new PrecheckWarning(change.field().warningCode(), entry.subjectId(),
                        "«" + entry.subjectName() + "» cambia " + change.describe() + " respecto del plan anterior.", change))
                .toList();
    }

    private static List<PrecheckWarning> corequisiteChanges(PlanSubjectEntry entry, PlanSubjectEntry previous,
                                                            Collection<PlanSubjectEntry> entries,
                                                            Collection<PlanSubjectEntry> previousEntries) {
        List<PrecheckWarning> warnings = new ArrayList<>();
        entry.corequisiteSubjectIds().stream()
                .filter(subjectId -> !previous.corequisiteSubjectIds().contains(subjectId))
                .map(subjectId -> new PrecheckWarning(PrecheckWarningCode.COREQUISITE_ADDED, entry.subjectId(),
                        "«" + entry.subjectName() + "» ahora tiene como correquisito a «" + nameIn(subjectId, entries) + "»."))
                .forEach(warnings::add);
        previous.corequisiteSubjectIds().stream()
                .filter(subjectId -> !entry.corequisiteSubjectIds().contains(subjectId))
                .map(subjectId -> new PrecheckWarning(PrecheckWarningCode.COREQUISITE_REMOVED, entry.subjectId(),
                        "«" + entry.subjectName() + "» ya no tiene como correquisito a «" + nameIn(subjectId, previousEntries)
                                + "»."))
                .forEach(warnings::add);
        return warnings;
    }

    private static String nameIn(Long subjectId, Collection<PlanSubjectEntry> entries) {
        return entries.stream().filter(entry -> entry.subjectId().equals(subjectId)).map(PlanSubjectEntry::subjectName)
                .findFirst().orElse("materia " + subjectId);
    }
}
