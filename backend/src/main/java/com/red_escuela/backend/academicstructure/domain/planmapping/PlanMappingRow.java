package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.Objects;

public record PlanMappingRow(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind, boolean proposed,
                             Boolean approvalTransfer, boolean carryRegularity, PlanMappingMergeRule mergeRule,
                             String notes) {

    public PlanMappingRow {
        Objects.requireNonNull(kind, "kind");
        requireShape(fromSubjectId, toSubjectId, kind);
        if ((kind == PlanMappingKind.REPLACED) != (approvalTransfer != null)) {
            throw new InvalidPlanMappingRowException("solo una materia reemplazada indica si pasa la aprobación");
        }
        if (mergeRule != null && !kind.hasOriginAndDestination()) {
            throw new InvalidPlanMappingRowException("solo una fila con origen y destino puede indicar la regla de fusión");
        }
    }

    public static PlanMappingRow same(Long subjectId) {
        return new PlanMappingRow(subjectId, subjectId, PlanMappingKind.SAME, false, null, true, null, null);
    }

    public static PlanMappingRow proposedRemoval(Long fromSubjectId) {
        return new PlanMappingRow(fromSubjectId, null, PlanMappingKind.REMOVED, true, null, false, null, null);
    }

    public static PlanMappingRow proposedAddition(Long toSubjectId) {
        return new PlanMappingRow(null, toSubjectId, PlanMappingKind.ADDED, true, null, false, null, null);
    }

    public boolean hasOrigin() {
        return fromSubjectId != null;
    }

    public boolean hasDestination() {
        return toSubjectId != null;
    }

    public boolean transfersApproval() {
        return kind.carriesApproval() || Boolean.TRUE.equals(approvalTransfer);
    }

    private static void requireShape(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind) {
        boolean valid = switch (kind) {
            case SAME -> fromSubjectId != null && fromSubjectId.equals(toSubjectId);
            case EQUIVALENT, REPLACED -> fromSubjectId != null && toSubjectId != null && !fromSubjectId.equals(toSubjectId);
            case REMOVED -> fromSubjectId != null && toSubjectId == null;
            case ADDED -> fromSubjectId == null && toSubjectId != null;
        };
        if (!valid) {
            throw new InvalidPlanMappingRowException("las materias de origen y destino no corresponden al tipo " + kind);
        }
    }
}
