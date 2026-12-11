package com.red_escuela.backend.evaluation.policy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TeacherSectionAssessmentLabelPolicyTest {

    @Test
    void examLabelsUseOrdinals() {
        assertThat(TeacherSectionAssessmentLabelPolicy.examLabel(1)).isEqualTo("1er parcial");
        assertThat(TeacherSectionAssessmentLabelPolicy.examLabel(2)).isEqualTo("2º parcial");
    }

    @Test
    void gradeLabelsFollowTheGradeType() {
        assertThat(TeacherSectionAssessmentLabelPolicy.gradeLabel("EXAM", 1)).isEqualTo("1er parcial");
        assertThat(TeacherSectionAssessmentLabelPolicy.gradeLabel("TP", 2)).isEqualTo("TP 2");
        assertThat(TeacherSectionAssessmentLabelPolicy.gradeLabel("TP", null)).isEqualTo("TP");
        assertThat(TeacherSectionAssessmentLabelPolicy.finalLabel()).isEqualTo("Final");
    }
}
