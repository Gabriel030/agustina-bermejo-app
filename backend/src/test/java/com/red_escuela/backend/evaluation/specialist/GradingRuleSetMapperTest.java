package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.RuleConditionDto;
import com.red_escuela.backend.evaluation.dto.RuleInstanceDto;
import com.red_escuela.backend.evaluation.entity.GradingRuleEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.DefaultGradingRuleSet;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.GradingThresholds;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GradingRuleSetMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 24, 10, 0);

    private final GradingRuleSetMapper mapper = new GradingRuleSetMapper();

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static GradingRuleSet defaultRuleSet() {
        return DefaultGradingRuleSet.of(new GradingThresholds(grade("4"), grade("7"), grade("7")), true, 2, 1);
    }

    @Test
    void givenTheDefaultRuleSet_whenConvertedToEntitiesAndBack_thenTheRuleSetIsTheSame() {
        GradingRuleSet original = defaultRuleSet();
        GradingRuleSetEntity entity = GradingRuleSetEntity.createDraft("Plantilla", mapper.toRuleEntities(original), 1L, NOW);

        GradingRuleSet restored = mapper.toRuleSet(entity.draftVersion().orElseThrow());

        assertThat(restored).isEqualTo(original);
    }

    @Test
    void givenAnAnyConditionRule_whenConvertedToEntities_thenTheRuleKeepsTheOrConnector() {
        List<GradingRuleEntity> entities = mapper.toRuleEntities(defaultRuleSet());

        assertThat(entities.get(2).getConnector()).isEqualTo(Connector.OR);
        assertThat(entities.get(1).getConnector()).isEqualTo(Connector.AND);
    }

    @Test
    void givenTheOtherwiseRule_whenConvertedToEntities_thenItIsMarkedAsOtherwise() {
        GradingRuleSetEntity entity = GradingRuleSetEntity.createDraft("Plantilla", mapper.toRuleEntities(defaultRuleSet()), 1L, NOW);
        List<GradingRuleEntity> entities = entity.draftVersion().orElseThrow().getRules();

        assertThat(entities).extracting(GradingRuleEntity::isOtherwise).containsExactly(false, false, false, true);
        assertThat(entities).extracting(GradingRuleEntity::getPosition).containsExactly(1, 2, 3, 4);
    }

    @Test
    void givenRequestsWithAnOrConnector_whenConvertedToARuleSet_thenEveryConditionAfterTheFirstUsesIt() {
        GradingRuleRequest anyFails = new GradingRuleRequest("Alguno desaprobado", Connector.OR, RuleOutcome.FAILED,
                List.of(condition(RuleInstanceKind.EXAM, 1, "4"), condition(RuleInstanceKind.EXAM, 2, "4")), List.of());
        GradingRuleRequest otherwise = new GradingRuleRequest("Resto", Connector.AND, RuleOutcome.GOES_TO_FINAL, List.of(), List.of());

        GradingRuleSet ruleSet = mapper.toRuleSet(List.of(anyFails, otherwise));

        assertThat(ruleSet.rules().get(0).conditions()).extracting(condition -> condition.connector())
                .containsExactly(Connector.AND, Connector.OR);
    }

    @Test
    void givenAnAverageInstanceWithANumber_whenConvertedToARuleSet_thenTheNumberIsIgnored() {
        GradingRuleRequest byAverage = new GradingRuleRequest("Promedio", Connector.AND, RuleOutcome.PROMOTES,
                List.of(condition(RuleInstanceKind.TOTAL_AVERAGE, 3, "7")), List.of());
        GradingRuleRequest otherwise = new GradingRuleRequest("Resto", Connector.AND, RuleOutcome.FAILED, List.of(), List.of());

        GradingRuleSet ruleSet = mapper.toRuleSet(List.of(byAverage, otherwise));

        assertThat(ruleSet.rules().get(0).conditions().get(0).instance().number()).isZero();
    }

    @Test
    void givenRequestsWithoutAnOtherwiseRule_whenConvertedToARuleSet_thenIsRejected() {
        GradingRuleRequest onlyConditional = new GradingRuleRequest("Parcial", Connector.AND, RuleOutcome.FAILED,
                List.of(condition(RuleInstanceKind.EXAM, 1, "4")), List.of());

        assertThatThrownBy(() -> mapper.toRuleSet(List.of(onlyConditional))).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenADraftEntity_whenConvertedToADetail_thenTheDraftCarriesItsRulesAndThereIsNoPublishedVersion() {
        GradingRuleSetEntity entity = GradingRuleSetEntity.createDraft("Plantilla", mapper.toRuleEntities(defaultRuleSet()), 1L, NOW);

        GradingRuleSetDetailResponse detail = mapper.toDetailResponse(entity);

        assertThat(detail.publishedVersion()).isNull();
        assertThat(detail.draftVersion().number()).isEqualTo(1);
        assertThat(detail.draftVersion().rules()).hasSize(4);
        assertThat(detail.draftVersion().rules().get(3).otherwise()).isTrue();
    }

    private static RuleConditionDto condition(RuleInstanceKind kind, int number, String threshold) {
        return new RuleConditionDto(new RuleInstanceDto(kind, number), ComparisonOperator.LESS, grade(threshold), null);
    }
}
