package com.red_escuela.backend.enrollment.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class PlanTransitionRecommendationPolicyTest {

    private final PlanTransitionRecommendationPolicy policy = new PlanTransitionRecommendationPolicy();

    private static TransitionAssessment assessment(TransitionVerdict verdict, TransitionCategory... categories) {
        return TransitionAssessment.of(verdict, Set.of(categories));
    }

    @Test
    void anOverdueCandidateIsRecommendedToApply() {
        TransitionRecommendation recommendation = policy.recommend(assessment(TransitionVerdict.CANDIDATE,
                TransitionCategory.FUERA_DE_PLAZO, TransitionCategory.CON_MATERIAS_NUEVAS));

        assertThat(recommendation.recommendation()).isEqualTo(PlanTransitionRecommendation.APPLY);
    }

    @Test
    void aCandidateWithinTermIsRecommendedToStayWithItsResolution() {
        TransitionRecommendation recommendation = policy.recommend(assessment(TransitionVerdict.CANDIDATE,
                TransitionCategory.CON_MATERIAS_NUEVAS));

        assertThat(recommendation.recommendation()).isEqualTo(PlanTransitionRecommendation.EXCLUDE);
        assertThat(recommendation.reason()).isNotBlank();
    }

    @Test
    void anOverdueProtectedStudentIsNeverRecommendedToApply() {
        TransitionRecommendation recommendation = policy.recommend(assessment(TransitionVerdict.PROTECTED,
                TransitionCategory.PROTEGIDO_FALTA_FINAL, TransitionCategory.FUERA_DE_PLAZO));

        assertThat(recommendation.recommendation()).isEqualTo(PlanTransitionRecommendation.EXCLUDE);
    }

    @Test
    void aBlockedStudentIsPostponedWhateverTheBlock() {
        assertThat(policy.recommend(assessment(TransitionVerdict.BLOCKED, TransitionCategory.EGRESO_EN_TRAMITE))
                .recommendation()).isEqualTo(PlanTransitionRecommendation.POSTPONE);
        assertThat(policy.recommend(assessment(TransitionVerdict.BLOCKED, TransitionCategory.DATOS_FALTANTES))
                .recommendation()).isEqualTo(PlanTransitionRecommendation.POSTPONE);
    }

    @Test
    void anExcludedStudentIsExcluded() {
        assertThat(policy.recommend(assessment(TransitionVerdict.EXCLUDED)).recommendation())
                .isEqualTo(PlanTransitionRecommendation.EXCLUDE);
    }

    @Test
    void anOverdueCandidateWithASubjectInProgressOrAPendingExamBoardIsPostponed() {
        assertThat(policy.recommend(assessment(TransitionVerdict.CANDIDATE, TransitionCategory.FUERA_DE_PLAZO,
                TransitionCategory.CON_CURSADA_EN_CURSO)).recommendation())
                .isEqualTo(PlanTransitionRecommendation.POSTPONE);
        assertThat(policy.recommend(assessment(TransitionVerdict.CANDIDATE, TransitionCategory.FUERA_DE_PLAZO,
                TransitionCategory.CON_FINAL_PENDIENTE_DE_MESA)).recommendation())
                .isEqualTo(PlanTransitionRecommendation.POSTPONE);
    }
}
