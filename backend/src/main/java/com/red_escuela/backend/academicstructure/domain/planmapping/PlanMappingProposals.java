package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class PlanMappingProposals {

    private PlanMappingProposals() {
    }

    public static List<PlanMappingRow> reconcile(List<PlanMappingRow> baseRows, Collection<Long> fromSubjectIds,
                                                 Collection<Long> toSubjectIds) {
        Set<Long> fromSubjects = new LinkedHashSet<>(fromSubjectIds);
        Set<Long> toSubjects = new LinkedHashSet<>(toSubjectIds);
        List<PlanMappingRow> rows = new ArrayList<>(baseRows.stream()
                .filter(row -> !row.proposed())
                .filter(row -> stillApplies(row, fromSubjects, toSubjects))
                .toList());
        Set<Long> coveredOrigins = originsOf(rows);
        Set<Long> coveredDestinations = destinationsOf(rows);
        for (Long subjectId : fromSubjects) {
            boolean continues = toSubjects.contains(subjectId) && !coveredDestinations.contains(subjectId);
            if (!coveredOrigins.contains(subjectId) && continues) {
                rows.add(PlanMappingRow.same(subjectId));
                coveredDestinations.add(subjectId);
            } else if (!coveredOrigins.contains(subjectId)) {
                rows.add(PlanMappingRow.proposedRemoval(subjectId));
            }
        }
        toSubjects.stream()
                .filter(subjectId -> !coveredDestinations.contains(subjectId))
                .map(PlanMappingRow::proposedAddition)
                .forEach(rows::add);
        return rows;
    }

    private static boolean stillApplies(PlanMappingRow row, Set<Long> fromSubjects, Set<Long> toSubjects) {
        boolean originApplies = !row.hasOrigin() || fromSubjects.contains(row.fromSubjectId());
        boolean destinationApplies = !row.hasDestination() || toSubjects.contains(row.toSubjectId());
        return originApplies && destinationApplies;
    }

    private static Set<Long> originsOf(List<PlanMappingRow> rows) {
        return rows.stream().filter(PlanMappingRow::hasOrigin).map(PlanMappingRow::fromSubjectId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Set<Long> destinationsOf(List<PlanMappingRow> rows) {
        return rows.stream().filter(PlanMappingRow::hasDestination).map(PlanMappingRow::toSubjectId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
