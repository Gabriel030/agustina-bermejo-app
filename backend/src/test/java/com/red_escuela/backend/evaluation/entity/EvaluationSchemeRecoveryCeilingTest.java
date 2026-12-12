package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class EvaluationSchemeRecoveryCeilingTest {

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static EvaluationScheme scheme(boolean hasFinal, String promotion) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setHasFinal(hasFinal);
        scheme.setMinRegularGrade(grade("4"));
        scheme.setMinApprovalGrade(grade("6"));
        scheme.setPromotionMinGrade(promotion == null ? null : grade(promotion));
        return scheme;
    }

    @Test
    void promotionalSchemeUsesThePromotionGradeAsTheCeiling() {
        assertThat(scheme(true, "7").recoveryCeiling()).isEqualTo(grade("7"));
    }

    @Test
    void mandatoryFinalSchemeUsesTheRegularGradeAsTheCeiling() {
        assertThat(scheme(true, null).recoveryCeiling()).isEqualTo(grade("4"));
    }

    @Test
    void schemeWithoutFinalUsesTheApprovalGradeAsTheCeiling() {
        assertThat(scheme(false, null).recoveryCeiling()).isEqualTo(grade("6"));
    }
}
