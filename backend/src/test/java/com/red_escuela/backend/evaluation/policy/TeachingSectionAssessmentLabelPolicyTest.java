package com.red_escuela.backend.evaluation.policy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TeachingSectionAssessmentLabelPolicyTest {

    @Test
    void examLabelsUseOrdinals() {
        assertThat(TeachingSectionAssessmentLabelPolicy.gradeLabel("EXAM", 1)).isEqualTo("1er parcial");
        assertThat(TeachingSectionAssessmentLabelPolicy.gradeLabel("EXAM", 2)).isEqualTo("2º parcial");
        assertThat(TeachingSectionAssessmentLabelPolicy.gradeLabel("EXAM", null)).isEqualTo("Parcial");
    }

    @Test
    void practicalWorkLabelsUseTheNumber() {
        assertThat(TeachingSectionAssessmentLabelPolicy.gradeLabel("TP", 2)).isEqualTo("TP 2");
        assertThat(TeachingSectionAssessmentLabelPolicy.gradeLabel("TP", null)).isEqualTo("TP");
    }

    @Test
    void unknownTypesFallBackToTheirName() {
        assertThat(TeachingSectionAssessmentLabelPolicy.gradeLabel("OTHER", 1)).isEqualTo("OTHER");
    }
}
