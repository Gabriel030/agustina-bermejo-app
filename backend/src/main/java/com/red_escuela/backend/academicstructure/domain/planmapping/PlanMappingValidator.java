package com.red_escuela.backend.academicstructure.domain.planmapping;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.shared.domain.Grade;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class PlanMappingValidator {

    private PlanMappingValidator() {
    }

    public static PlanMappingValidation validate(PlanMappingFacts facts) {
        List<PlanMappingIssue> errors = new ArrayList<>();
        errors.addAll(rowsOutsideThePlans(facts));
        errors.addAll(duplicateRows(facts));
        errors.addAll(unmappedOrigins(facts));
        errors.addAll(unmappedDestinations(facts));
        errors.addAll(contradictoryRemovals(facts));
        errors.addAll(contradictoryAdditions(facts));
        errors.addAll(subjectsRemovedAndAdded(facts));
        errors.addAll(unconfirmedApprovedSubjects(facts));
        errors.addAll(mergeRuleIssues(facts));
        errors.addAll(creditIssues(facts.toPlanCredits()));
        List<PlanMappingIssue> warnings = new ArrayList<>();
        warnings.addAll(prerequisiteDifferences(facts));
        warnings.addAll(prerequisitesOnAddedSubjects(facts));
        return new PlanMappingValidation(errors, warnings);
    }

    private static List<PlanMappingIssue> rowsOutsideThePlans(PlanMappingFacts facts) {
        List<PlanMappingIssue> issues = new ArrayList<>();
        for (PlanMappingRow row : facts.rows()) {
            if (row.hasOrigin() && !facts.fromEntries().containsKey(row.fromSubjectId())) {
                issues.add(new PlanMappingIssue(PlanMappingIssueCode.SUBJECT_OUTSIDE_FROM_PLAN, row.fromSubjectId(),
                        "«" + facts.nameOf(row.fromSubjectId()) + "» no está en el plan de origen."));
            }
            if (row.hasDestination() && !facts.toEntries().containsKey(row.toSubjectId())) {
                issues.add(new PlanMappingIssue(PlanMappingIssueCode.SUBJECT_OUTSIDE_TO_PLAN, row.toSubjectId(),
                        "«" + facts.nameOf(row.toSubjectId()) + "» no está en el plan nuevo."));
            }
        }
        return issues;
    }

    private static List<PlanMappingIssue> duplicateRows(PlanMappingFacts facts) {
        Set<RowIdentity> seen = new HashSet<>();
        Set<RowIdentity> reported = new HashSet<>();
        List<PlanMappingIssue> issues = new ArrayList<>();
        for (PlanMappingRow row : facts.rows()) {
            RowIdentity identity = new RowIdentity(row.fromSubjectId(), row.toSubjectId(), row.kind());
            if (!seen.add(identity) && reported.add(identity)) {
                Long subjectId = row.hasOrigin() ? row.fromSubjectId() : row.toSubjectId();
                issues.add(new PlanMappingIssue(PlanMappingIssueCode.DUPLICATE_ROW, subjectId,
                        "«" + facts.nameOf(subjectId) + "» figura más de una vez con el mismo tipo y los mismos destinos."));
            }
        }
        return issues;
    }

    private static List<PlanMappingIssue> subjectsRemovedAndAdded(PlanMappingFacts facts) {
        Set<Long> addedSubjects = facts.rows().stream().filter(row -> row.kind() == PlanMappingKind.ADDED)
                .map(PlanMappingRow::toSubjectId).collect(Collectors.toSet());
        return facts.rows().stream()
                .filter(row -> row.kind() == PlanMappingKind.REMOVED && addedSubjects.contains(row.fromSubjectId()))
                .map(row -> new PlanMappingIssue(PlanMappingIssueCode.SUBJECT_REMOVED_AND_ADDED, row.fromSubjectId(),
                        "«" + facts.nameOf(row.fromSubjectId()) + "» figura como eliminada y también como agregada: "
                                + "si sigue en el plan nuevo, mapeala como la misma materia."))
                .toList();
    }

    private static List<PlanMappingIssue> unmappedOrigins(PlanMappingFacts facts) {
        Set<Long> mappedOrigins = facts.rows().stream().filter(PlanMappingRow::hasOrigin)
                .map(PlanMappingRow::fromSubjectId).collect(Collectors.toSet());
        return facts.fromEntries().values().stream()
                .filter(entry -> !mappedOrigins.contains(entry.subjectId()))
                .map(entry -> new PlanMappingIssue(PlanMappingIssueCode.FROM_SUBJECT_UNMAPPED, entry.subjectId(),
                        "«" + entry.subjectName() + "» del plan anterior no tiene destino definido."))
                .toList();
    }

    private static List<PlanMappingIssue> unmappedDestinations(PlanMappingFacts facts) {
        Set<Long> mappedDestinations = facts.rows().stream().filter(PlanMappingRow::hasDestination)
                .map(PlanMappingRow::toSubjectId).collect(Collectors.toSet());
        return facts.toEntries().values().stream()
                .filter(entry -> !mappedDestinations.contains(entry.subjectId()))
                .map(entry -> new PlanMappingIssue(PlanMappingIssueCode.TO_SUBJECT_UNMAPPED, entry.subjectId(),
                        "«" + entry.subjectName() + "» del plan nuevo no figura en el mapeo."))
                .toList();
    }

    private static List<PlanMappingIssue> contradictoryRemovals(PlanMappingFacts facts) {
        Set<Long> continuingOrigins = facts.rows().stream()
                .filter(row -> row.hasOrigin() && row.hasDestination())
                .map(PlanMappingRow::fromSubjectId).collect(Collectors.toSet());
        return facts.rows().stream()
                .filter(row -> row.kind() == PlanMappingKind.REMOVED && continuingOrigins.contains(row.fromSubjectId()))
                .map(row -> new PlanMappingIssue(PlanMappingIssueCode.REMOVED_SUBJECT_ALSO_MAPPED, row.fromSubjectId(),
                        "«" + facts.nameOf(row.fromSubjectId()) + "» figura como eliminada y también con un destino."))
                .toList();
    }

    private static List<PlanMappingIssue> contradictoryAdditions(PlanMappingFacts facts) {
        Set<Long> inheritedDestinations = facts.rows().stream()
                .filter(row -> row.hasOrigin() && row.hasDestination())
                .map(PlanMappingRow::toSubjectId).collect(Collectors.toSet());
        return facts.rows().stream()
                .filter(row -> row.kind() == PlanMappingKind.ADDED && inheritedDestinations.contains(row.toSubjectId()))
                .map(row -> new PlanMappingIssue(PlanMappingIssueCode.ADDED_SUBJECT_ALSO_MAPPED, row.toSubjectId(),
                        "«" + facts.nameOf(row.toSubjectId()) + "» figura como agregada y también como destino de otra materia."))
                .toList();
    }

    private static List<PlanMappingIssue> unconfirmedApprovedSubjects(PlanMappingFacts facts) {
        return facts.rows().stream()
                .filter(row -> row.hasOrigin() && row.proposed() && facts.hasStudentsIn(row.fromSubjectId()))
                .map(row -> unconfirmedSubject(row, facts))
                .toList();
    }

    private static PlanMappingIssue unconfirmedSubject(PlanMappingRow row, PlanMappingFacts facts) {
        Long subjectId = row.fromSubjectId();
        String students = studentsDescription(facts.approvalsOf(subjectId), facts.regularStudentsOf(subjectId));
        String consequence = row.kind() == PlanMappingKind.REMOVED
                ? "Si queda eliminada, se conserva en el historial y no cuenta para el plan nuevo: confirmalo."
                : "Confirmá su destino.";
        return new PlanMappingIssue(PlanMappingIssueCode.APPROVED_SUBJECT_UNCONFIRMED, subjectId,
                "«" + facts.nameOf(subjectId) + "» " + students + ". " + consequence);
    }

    private static String studentsDescription(int approved, int regularOrAttending) {
        List<String> parts = new ArrayList<>();
        if (approved > 0) {
            parts.add("la aprobaron " + approved + " alumnos");
        }
        if (regularOrAttending > 0) {
            parts.add("la tienen regular o la cursan " + regularOrAttending + " alumnos");
        }
        return String.join(" y ", parts);
    }

    private static List<PlanMappingIssue> mergeRuleIssues(PlanMappingFacts facts) {
        Map<Long, List<PlanMappingRow>> approvingRowsByDestination = facts.rows().stream().distinct()
                .filter(row -> row.hasOrigin() && row.hasDestination() && row.transfersApproval())
                .collect(Collectors.groupingBy(PlanMappingRow::toSubjectId, LinkedHashMap::new, Collectors.toList()));
        List<PlanMappingIssue> issues = new ArrayList<>();
        approvingRowsByDestination.forEach((destinationId, rows) -> issues.addAll(mergeRuleIssuesOf(destinationId, rows, facts)));
        facts.rows().stream()
                .filter(row -> row.mergeRule() != null && !row.transfersApproval())
                .map(row -> mergeRuleUnexpected(row, facts))
                .forEach(issues::add);
        return issues;
    }

    private static List<PlanMappingIssue> mergeRuleIssuesOf(Long destinationId, List<PlanMappingRow> rows,
                                                            PlanMappingFacts facts) {
        if (rows.size() == 1) {
            PlanMappingRow row = rows.getFirst();
            return row.mergeRule() == null ? List.of() : List.of(mergeRuleUnexpected(row, facts));
        }
        List<PlanMappingIssue> issues = new ArrayList<>();
        rows.stream()
                .filter(row -> row.mergeRule() == null)
                .map(row -> new PlanMappingIssue(PlanMappingIssueCode.MERGE_RULE_MISSING, row.fromSubjectId(),
                        "«" + facts.nameOf(destinationId) + "» recibe la aprobación de varias materias: indicá si exige todas "
                                + "o alcanza con una (falta en «" + facts.nameOf(row.fromSubjectId()) + "»)."))
                .forEach(issues::add);
        long distinctRules = rows.stream().map(PlanMappingRow::mergeRule).filter(Objects::nonNull).distinct().count();
        if (distinctRules > 1) {
            issues.add(new PlanMappingIssue(PlanMappingIssueCode.MERGE_RULE_INCONSISTENT, destinationId,
                    "«" + facts.nameOf(destinationId) + "» tiene reglas de fusión distintas según la materia de origen: "
                            + "tienen que coincidir."));
        }
        return issues;
    }

    private static PlanMappingIssue mergeRuleUnexpected(PlanMappingRow row, PlanMappingFacts facts) {
        return new PlanMappingIssue(PlanMappingIssueCode.MERGE_RULE_UNEXPECTED, row.fromSubjectId(),
                "«" + facts.nameOf(row.fromSubjectId()) + "» tiene regla de fusión pero no se fusiona con otra materia.");
    }

    private static List<PlanMappingIssue> creditIssues(PlanCredits credits) {
        if (!credits.totalsDefined()) {
            return List.of(new PlanMappingIssue(PlanMappingIssueCode.TOTALS_UNDEFINED, null,
                    "El plan nuevo no tiene definidos los años de duración y los créditos requeridos."));
        }
        if (!credits.sufficient()) {
            return List.of(new PlanMappingIssue(PlanMappingIssueCode.CREDITS_INSUFFICIENT, null,
                    "Las materias del plan nuevo suman " + credits.availableCredits() + " créditos y el plan exige "
                            + credits.requiredCredits() + ": faltan " + credits.missingCredits() + "."));
        }
        return List.of();
    }

    private static List<PlanMappingIssue> prerequisiteDifferences(PlanMappingFacts facts) {
        Map<Long, Set<Long>> destinationsByOrigin = destinationsByOrigin(facts.rows());
        Set<Long> removedOrigins = removedOrigins(facts.rows());
        List<PlanMappingIssue> issues = new ArrayList<>();
        for (PlanMappingRow row : facts.rows()) {
            PlanSubjectEntry fromEntry = facts.fromEntries().get(row.fromSubjectId());
            PlanSubjectEntry toEntry = facts.toEntries().get(row.toSubjectId());
            if (row.transfersApproval() && fromEntry != null && toEntry != null) {
                issues.addAll(droppedPrerequisites(fromEntry, toEntry, removedOrigins, facts));
                issues.addAll(differencesBetween(fromEntry, toEntry, destinationsByOrigin, facts));
            }
        }
        return issues;
    }

    private static Map<Long, Set<Long>> destinationsByOrigin(List<PlanMappingRow> rows) {
        Map<Long, Set<Long>> destinationsByOrigin = new HashMap<>();
        rows.stream()
                .filter(row -> row.hasOrigin() && row.hasDestination())
                .forEach(row -> destinationsByOrigin
                        .computeIfAbsent(row.fromSubjectId(), origin -> new LinkedHashSet<>()).add(row.toSubjectId()));
        return destinationsByOrigin;
    }

    private static Set<Long> removedOrigins(List<PlanMappingRow> rows) {
        return rows.stream().filter(row -> row.kind() == PlanMappingKind.REMOVED)
                .map(PlanMappingRow::fromSubjectId).collect(Collectors.toSet());
    }

    private static List<PlanMappingIssue> droppedPrerequisites(PlanSubjectEntry fromEntry, PlanSubjectEntry toEntry,
                                                               Set<Long> removedOrigins, PlanMappingFacts facts) {
        return fromEntry.prerequisites().stream()
                .filter(prerequisite -> removedOrigins.contains(prerequisite.subjectId()))
                .map(prerequisite -> new PlanMappingIssue(PlanMappingIssueCode.PREREQUISITE_DROPPED, toEntry.subjectId(),
                        "«" + toEntry.subjectName() + "» exigía «" + facts.nameOf(prerequisite.subjectId())
                                + "», que ya no está en el plan nuevo: la correlativa se descarta."))
                .toList();
    }

    private static List<PlanMappingIssue> differencesBetween(PlanSubjectEntry fromEntry, PlanSubjectEntry toEntry,
                                                             Map<Long, Set<Long>> destinationsByOrigin,
                                                             PlanMappingFacts facts) {
        Map<PrerequisiteKey, Grade> previous = translatedPrerequisites(fromEntry, destinationsByOrigin);
        Map<PrerequisiteKey, Grade> current = prerequisitesOf(toEntry);
        List<PlanMappingIssue> issues = new ArrayList<>();
        for (Map.Entry<PrerequisiteKey, Grade> prerequisite : current.entrySet()) {
            PrerequisiteKey key = prerequisite.getKey();
            String requirement = describe(key, facts);
            if (!previous.containsKey(key)) {
                issues.add(new PlanMappingIssue(PlanMappingIssueCode.PREREQUISITE_ADDED, toEntry.subjectId(),
                        "«" + toEntry.subjectName() + "» ahora exige " + requirement + "."));
            } else if (!Objects.equals(previous.get(key), prerequisite.getValue())) {
                issues.add(new PlanMappingIssue(PlanMappingIssueCode.PREREQUISITE_MIN_GRADE_CHANGED, toEntry.subjectId(),
                        "«" + toEntry.subjectName() + "» cambia la nota mínima de " + requirement + "."));
            }
        }
        for (PrerequisiteKey key : previous.keySet()) {
            if (!current.containsKey(key)) {
                issues.add(new PlanMappingIssue(PlanMappingIssueCode.PREREQUISITE_REMOVED, toEntry.subjectId(),
                        "«" + toEntry.subjectName() + "» ya no exige " + describe(key, facts) + "."));
            }
        }
        return issues;
    }

    private static Map<PrerequisiteKey, Grade> translatedPrerequisites(PlanSubjectEntry fromEntry,
                                                                       Map<Long, Set<Long>> destinationsByOrigin) {
        Map<PrerequisiteKey, Grade> translated = new LinkedHashMap<>();
        for (PlanPrerequisite prerequisite : fromEntry.prerequisites()) {
            Set<Long> destinations = destinationsByOrigin.getOrDefault(prerequisite.subjectId(), Set.of());
            destinations.forEach(destination -> translated.put(
                    new PrerequisiteKey(destination, prerequisite.requirementType()), prerequisite.minGrade()));
        }
        return translated;
    }

    private static Map<PrerequisiteKey, Grade> prerequisitesOf(PlanSubjectEntry entry) {
        Map<PrerequisiteKey, Grade> prerequisites = new LinkedHashMap<>();
        entry.prerequisites().forEach(prerequisite -> prerequisites.put(
                new PrerequisiteKey(prerequisite.subjectId(), prerequisite.requirementType()), prerequisite.minGrade()));
        return prerequisites;
    }

    private static List<PlanMappingIssue> prerequisitesOnAddedSubjects(PlanMappingFacts facts) {
        Set<Long> addedSubjects = facts.rows().stream()
                .filter(row -> row.kind() == PlanMappingKind.ADDED)
                .map(PlanMappingRow::toSubjectId).collect(Collectors.toSet());
        List<PlanMappingIssue> issues = new ArrayList<>();
        for (PlanSubjectEntry entry : facts.toEntries().values()) {
            entry.prerequisites().stream()
                    .filter(prerequisite -> addedSubjects.contains(prerequisite.subjectId()))
                    .map(prerequisite -> new PlanMappingIssue(PlanMappingIssueCode.PREREQUISITE_ON_ADDED_SUBJECT,
                            entry.subjectId(), "«" + entry.subjectName() + "» exige «" + facts.nameOf(prerequisite.subjectId())
                                    + "», que es nueva: nadie la tiene aprobada todavía."))
                    .forEach(issues::add);
        }
        return issues;
    }

    private static String describe(PrerequisiteKey key, PlanMappingFacts facts) {
        String condition = key.requirementType() == RequirementType.APPROVED ? "aprobada" : "con la cursada aprobada";
        return "«" + facts.nameOf(key.subjectId()) + "» " + condition;
    }

    private record RowIdentity(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind) {
    }

    private record PrerequisiteKey(Long subjectId, RequirementType requirementType) {
    }
}
