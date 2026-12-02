package com.red_escuela.backend.evaluation.api;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalPendingLabelTest {

    @Test
    void joinsTheMissingSubjectNamesWithCommas() {
        assertThat(ApprovalPendingLabel.of(List.of("Didáctica", "Lingüística")))
                .isEqualTo("Promocionada, falta: Didáctica, Lingüística");
    }

    @Test
    void singleMissingSubjectHasNoSeparator() {
        assertThat(ApprovalPendingLabel.of(List.of("Didáctica"))).isEqualTo("Promocionada, falta: Didáctica");
    }
}
