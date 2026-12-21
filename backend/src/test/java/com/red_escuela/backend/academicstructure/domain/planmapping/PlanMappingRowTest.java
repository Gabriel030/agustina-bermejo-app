package com.red_escuela.backend.academicstructure.domain.planmapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PlanMappingRowTest {

    @Test
    void sameAndEquivalentCarryRegularityByDefault() {
        PlanMappingRow same = PlanMappingRow.declared(1L, 1L, PlanMappingKind.SAME, false, null, null, null, null);
        PlanMappingRow equivalent = PlanMappingRow.declared(1L, 2L, PlanMappingKind.EQUIVALENT, false, null, null, null, null);

        assertThat(same.carryRegularity()).isTrue();
        assertThat(equivalent.carryRegularity()).isTrue();
    }

    @Test
    void replacedTransfersApprovalAndDoesNotCarryRegularityByDefault() {
        PlanMappingRow replaced = PlanMappingRow.declared(1L, 2L, PlanMappingKind.REPLACED, false, null, null, null, null);

        assertThat(replaced.approvalTransfer()).isTrue();
        assertThat(replaced.carryRegularity()).isFalse();
    }

    @Test
    void removedAndAddedCarryNothingByDefault() {
        PlanMappingRow removed = PlanMappingRow.declared(1L, null, PlanMappingKind.REMOVED, false, null, null, null, null);
        PlanMappingRow added = PlanMappingRow.declared(null, 2L, PlanMappingKind.ADDED, false, null, null, null, null);

        assertThat(removed.carryRegularity()).isFalse();
        assertThat(added.carryRegularity()).isFalse();
        assertThat(removed.approvalTransfer()).isNull();
    }

    @Test
    void explicitValuesOverrideTheDefaults() {
        PlanMappingRow equivalent = PlanMappingRow.declared(1L, 2L, PlanMappingKind.EQUIVALENT, false, null, false, null, null);
        PlanMappingRow replaced = PlanMappingRow.declared(1L, 2L, PlanMappingKind.REPLACED, false, false, true, null, null);

        assertThat(equivalent.carryRegularity()).isFalse();
        assertThat(replaced.approvalTransfer()).isFalse();
        assertThat(replaced.carryRegularity()).isTrue();
    }

    @Test
    void approvalTransferOnAKindThatIsNotReplacedIsRejected() {
        assertThatThrownBy(() -> PlanMappingRow.declared(1L, 2L, PlanMappingKind.EQUIVALENT, false, true, null, null, null))
                .isInstanceOf(InvalidPlanMappingRowException.class);
    }

    @Test
    void sameWithDifferentSubjectsIsRejected() {
        assertThatThrownBy(() -> PlanMappingRow.declared(1L, 2L, PlanMappingKind.SAME, false, null, null, null, null))
                .isInstanceOf(InvalidPlanMappingRowException.class);
    }

    @Test
    void aMergeRuleOnARemovalIsRejected() {
        assertThatThrownBy(() -> PlanMappingRow.declared(1L, null, PlanMappingKind.REMOVED, false, null, null,
                PlanMappingMergeRule.ALL, null)).isInstanceOf(InvalidPlanMappingRowException.class);
    }
}
