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
        for (PlanSubjectEntry entry : entries) {
            PlanSubjectEntry previous = previousBySubject.get(entry.subjectId());
            if (previous != null && !entry.hasSamePlacementAs(previous)) {
                warnings.add(placementChanged(entry));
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

    private static PrecheckWarning placementChanged(PlanSubjectEntry entry) {
        return new PrecheckWarning(PrecheckWarningCode.SUBJECT_PLACEMENT_CHANGED, entry.subjectId(),
                "«" + entry.subjectName() + "» se repite con otros datos que en el plan anterior: "
                        + "¿es la misma materia o una nueva?");
    }
}
