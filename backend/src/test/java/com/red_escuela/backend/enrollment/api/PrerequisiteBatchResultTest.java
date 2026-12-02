package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.enrollment.policy.PrerequisiteStanding;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PrerequisiteBatchResultTest {

    private PrerequisiteDetail detail(String name, boolean met) {
        return new PrerequisiteDetail(1L, "C", name, RequirementType.APPROVED,
                met ? PrerequisiteStanding.APPROVED : PrerequisiteStanding.NOT_TAKEN, met, null, null);
    }

    @Test
    void unmetResultListsOnlyTheSubjectsThatAreNotMet() {
        var result = new PrerequisiteBatchResult(PrerequisiteOutcome.UNMET,
                List.of(detail("Didáctica", false), detail("Lingüística", true), detail("Historia", false)));

        assertThat(result.unmetSubjectNames()).containsExactly("Didáctica", "Historia");
    }

    @Test
    void waivedResultListsNothingEvenIfDetailsAreNotMet() {
        var result = new PrerequisiteBatchResult(PrerequisiteOutcome.WAIVED, List.of(detail("Didáctica", false)));

        assertThat(result.unmetSubjectNames()).isEmpty();
    }

    @Test
    void metResultListsNothing() {
        var result = new PrerequisiteBatchResult(PrerequisiteOutcome.MET, List.of(detail("Didáctica", true)));

        assertThat(result.unmetSubjectNames()).isEmpty();
    }
}
