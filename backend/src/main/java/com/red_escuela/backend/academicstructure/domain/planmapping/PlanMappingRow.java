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

    public static PlanMappingRow declared(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind, boolean proposed,
                                          Boolean approvalTransfer, Boolean carryRegularity, PlanMappingMergeRule mergeRule,
                                          String notes) {
        Objects.requireNonNull(kind, "kind");
        if (approvalTransfer != null && kind != PlanMappingKind.REPLACED) {
            throw new InvalidPlanMappingRowException("solo una materia reemplazada indica si pasa la aprobación");
        }
        if (mergeRule != null && !kind.hasOriginAndDestination()) {
            throw new InvalidPlanMappingRowException("solo una fila con origen y destino puede indicar la regla de fusión");
        }
        return switch (kind) {
            case SAME, EQUIVALENT -> carryingApproval(fromSubjectId, toSubjectId, kind, proposed, carryRegularity, mergeRule,
                    notes);
            case REPLACED -> replaced(fromSubjectId, toSubjectId, proposed, approvalTransfer, carryRegularity, mergeRule,
                    notes);
            case REMOVED -> removed(fromSubjectId, proposed, notes, carryRegularity);
            case ADDED -> added(toSubjectId, proposed, notes, carryRegularity);
        };
    }

    public static PlanMappingRow same(Long subjectId) {
        return carryingApproval(subjectId, subjectId, PlanMappingKind.SAME, false, null, null, null);
    }

    public static PlanMappingRow equivalent(Long fromSubjectId, Long toSubjectId, boolean proposed, Boolean carryRegularity,
                                            PlanMappingMergeRule mergeRule, String notes) {
        return carryingApproval(fromSubjectId, toSubjectId, PlanMappingKind.EQUIVALENT, proposed, carryRegularity, mergeRule,
                notes);
    }

    public static PlanMappingRow replaced(Long fromSubjectId, Long toSubjectId, boolean proposed, Boolean approvalTransfer,
                                          Boolean carryRegularity, PlanMappingMergeRule mergeRule, String notes) {
        return new PlanMappingRow(fromSubjectId, toSubjectId, PlanMappingKind.REPLACED, proposed,
                approvalTransfer == null ? Boolean.TRUE : approvalTransfer,
                carryRegularity != null && carryRegularity, mergeRule, notes);
    }

    public static PlanMappingRow proposedRemoval(Long fromSubjectId) {
        return removed(fromSubjectId, true, null, null);
    }

    public static PlanMappingRow proposedAddition(Long toSubjectId) {
        return added(toSubjectId, true, null, null);
    }

    private static PlanMappingRow removed(Long fromSubjectId, boolean proposed, String notes, Boolean carryRegularity) {
        return new PlanMappingRow(fromSubjectId, null, PlanMappingKind.REMOVED, proposed, null,
                carryRegularity != null && carryRegularity, null, notes);
    }

    private static PlanMappingRow added(Long toSubjectId, boolean proposed, String notes, Boolean carryRegularity) {
        return new PlanMappingRow(null, toSubjectId, PlanMappingKind.ADDED, proposed, null,
                carryRegularity != null && carryRegularity, null, notes);
    }

    private static PlanMappingRow carryingApproval(Long fromSubjectId, Long toSubjectId, PlanMappingKind kind, boolean proposed,
                                                   Boolean carryRegularity, PlanMappingMergeRule mergeRule, String notes) {
        return new PlanMappingRow(fromSubjectId, toSubjectId, kind, proposed, null,
                carryRegularity == null || carryRegularity, mergeRule, notes);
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
