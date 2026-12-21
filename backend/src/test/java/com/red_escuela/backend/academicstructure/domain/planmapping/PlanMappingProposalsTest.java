package com.red_escuela.backend.academicstructure.domain.planmapping;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlanMappingProposalsTest {

    @Test
    void sharedSubjectsAreSameAndTheRestAreProposedRemovalsAndAdditions() {
        List<PlanMappingRow> rows = PlanMappingProposals.reconcile(List.of(), List.of(1L, 2L), List.of(1L, 3L));

        assertThat(rows).containsExactly(PlanMappingRow.same(1L), PlanMappingRow.proposedRemoval(2L),
                PlanMappingRow.proposedAddition(3L));
    }

    @Test
    void confirmedRowsAreKeptAndOnlyTheGapsAreProposed() {
        PlanMappingRow replaced = new PlanMappingRow(2L, 3L, PlanMappingKind.REPLACED, false, true, false, null, "Nuevo enfoque");

        List<PlanMappingRow> rows = PlanMappingProposals.reconcile(List.of(replaced), List.of(1L, 2L), List.of(1L, 3L, 4L));

        assertThat(rows).containsExactly(replaced, PlanMappingRow.same(1L), PlanMappingRow.proposedAddition(4L));
    }

    @Test
    void rowsOfSubjectsThatLeftThePlansAreDropped() {
        PlanMappingRow equivalent = new PlanMappingRow(2L, 3L, PlanMappingKind.EQUIVALENT, false, null, true, null, null);

        List<PlanMappingRow> rows = PlanMappingProposals.reconcile(List.of(equivalent), List.of(2L), List.of(5L));

        assertThat(rows).containsExactly(PlanMappingRow.proposedRemoval(2L), PlanMappingRow.proposedAddition(5L));
    }

    @Test
    void aSubjectRemovedAndThenAddedBackEndsUpAsSameAfterRefreshing() {
        List<PlanMappingRow> proposedWhileRemoved = PlanMappingProposals.reconcile(List.of(), List.of(1L, 2L), List.of(1L));
        assertThat(proposedWhileRemoved).containsExactly(PlanMappingRow.same(1L), PlanMappingRow.proposedRemoval(2L));

        List<PlanMappingRow> rows = PlanMappingProposals.reconcile(proposedWhileRemoved, List.of(1L, 2L), List.of(1L, 2L));

        assertThat(rows).containsExactly(PlanMappingRow.same(1L), PlanMappingRow.same(2L));
    }

    @Test
    void proposedRowsAreRegeneratedFromScratchWhileConfirmedOnesSurvive() {
        PlanMappingRow confirmedRemoval = new PlanMappingRow(2L, null, PlanMappingKind.REMOVED, false, null, false, null, null);
        List<PlanMappingRow> base = List.of(PlanMappingRow.same(1L), confirmedRemoval, PlanMappingRow.proposedAddition(3L));

        List<PlanMappingRow> rows = PlanMappingProposals.reconcile(base, List.of(1L, 2L), List.of(1L, 3L));

        assertThat(rows).containsExactly(PlanMappingRow.same(1L), confirmedRemoval, PlanMappingRow.proposedAddition(3L));
    }
}
