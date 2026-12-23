package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.shared.domain.Grade;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;

public final class EvaluationSchemeFixtures {

    private EvaluationSchemeFixtures() {
    }

    public static Long persistEvaluationSchemeId(EntityManager entityManager) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Esquema de prueba");
        scheme.setExamCountExpected(1);
        scheme.setTpCountExpected(0);
        scheme.setHasFinal(false);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(Grade.of(BigDecimal.valueOf(4.0)));
        scheme.setMinApprovalGrade(Grade.of(BigDecimal.valueOf(6.0)));
        entityManager.persist(scheme);
        return scheme.getId();
    }
}
