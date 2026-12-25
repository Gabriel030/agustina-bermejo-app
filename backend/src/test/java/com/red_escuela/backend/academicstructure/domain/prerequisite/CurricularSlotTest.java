package com.red_escuela.backend.academicstructure.domain.prerequisite;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import org.junit.jupiter.api.Test;

class CurricularSlotTest {

    @Test
    void firstTermOfYearOneEndsBeforeFirstTermOfYearTwo() {
        CurricularSlot earlier = new CurricularSlot(1, CurricularTerm.FIRST);
        CurricularSlot later = new CurricularSlot(2, CurricularTerm.FIRST);

        assertThat(earlier.endsBeforeStartOf(later)).isTrue();
    }

    @Test
    void firstTermEndsBeforeTheSecondTermOfTheSameYear() {
        CurricularSlot first = new CurricularSlot(2, CurricularTerm.FIRST);
        CurricularSlot second = new CurricularSlot(2, CurricularTerm.SECOND);

        assertThat(first.endsBeforeStartOf(second)).isTrue();
    }

    @Test
    void aSlotDoesNotEndBeforeItself() {
        CurricularSlot slot = new CurricularSlot(2, CurricularTerm.SECOND);

        assertThat(slot.endsBeforeStartOf(slot)).isFalse();
    }

    @Test
    void anAnnualSlotOverlapsBothTermsOfItsYear() {
        CurricularSlot annual = new CurricularSlot(2, CurricularTerm.ANNUAL);

        assertThat(annual.endsBeforeStartOf(new CurricularSlot(2, CurricularTerm.SECOND))).isFalse();
        assertThat(new CurricularSlot(2, CurricularTerm.FIRST).endsBeforeStartOf(annual)).isFalse();
        assertThat(annual.endsBeforeStartOf(new CurricularSlot(3, CurricularTerm.FIRST))).isTrue();
    }

    @Test
    void aSlotWithoutYearOrTermIsNotPlaced() {
        assertThat(new CurricularSlot(null, CurricularTerm.FIRST).isPlaced()).isFalse();
        assertThat(new CurricularSlot(1, null).isPlaced()).isFalse();
        assertThat(new CurricularSlot(1, CurricularTerm.FIRST).isPlaced()).isTrue();
    }
}
