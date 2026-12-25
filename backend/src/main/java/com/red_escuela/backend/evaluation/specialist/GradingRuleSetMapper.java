package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetVersionResponse;
import com.red_escuela.backend.evaluation.dto.RuleConditionDto;
import com.red_escuela.backend.evaluation.dto.RuleInstanceDto;
import com.red_escuela.backend.evaluation.entity.GradingRuleConditionEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import com.red_escuela.backend.evaluation.entity.PersistedRuleInstance;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.GradingRule;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.RuleCondition;
import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

@Component
public class GradingRuleSetMapper {

    public static final String SYSTEM_DEFAULT_NAME = "Plantilla por defecto del sistema";

    public GradingRuleSet toRuleSet(List<GradingRuleRequest> requests) {
        return new GradingRuleSet(requests.stream().map(this::toRule).toList());
    }

    public GradingRuleSet toRuleSet(GradingRuleSetVersionEntity version) {
        return new GradingRuleSet(version.getRules().stream().map(this::toRule).toList());
    }

    public List<GradingRuleEntity> toRuleEntities(GradingRuleSet ruleSet) {
        return ruleSet.rules().stream().map(this::toRuleEntity).toList();
    }

    public GradingRuleSetDetailResponse toDetailResponse(GradingRuleSetEntity ruleSet) {
        return new GradingRuleSetDetailResponse(
                ruleSet.getId(),
                ruleSet.getName(),
                ruleSet.getFamily(),
                ruleSet.getStatus(),
                ruleSet.getRevision(),
                ruleSet.getCreatedById(),
                ruleSet.getCreatedAt(),
                ruleSet.getUpdatedById(),
                ruleSet.getUpdatedAt(),
                ruleSet.latestPublishedVersion().map(this::toVersionResponse).orElse(null),
                ruleSet.draftVersion().map(this::toVersionResponse).orElse(null));
    }

    public GradingRuleSetSummaryResponse toSummaryResponse(GradingRuleSetEntity ruleSet) {
        return new GradingRuleSetSummaryResponse(
                ruleSet.getId(),
                ruleSet.getName(),
                false,
                ruleSet.getStatus(),
                ruleSet.latestPublishedVersion().map(GradingRuleSetVersionEntity::getNumber).orElse(null),
                ruleSet.draftVersion().map(GradingRuleSetVersionEntity::getNumber).orElse(null),
                ruleSet.getUpdatedAt(),
                ruleSet.getUpdatedById());
    }

    public GradingRuleSetSummaryResponse systemDefaultSummary() {
        return new GradingRuleSetSummaryResponse(null, SYSTEM_DEFAULT_NAME, true, GradingRuleSetStatus.ACTIVE, 1, null, null, null);
    }

    private GradingRule toRule(GradingRuleRequest request) {
        List<RuleInstance> conditionInstances = request.conditions().stream().map(condition -> toInstance(condition.instance())).toList();
        List<RuleCondition> conditions = IntStream.range(0, conditionInstances.size())
                .mapToObj(index -> toCondition(request, index, conditionInstances.get(index)))
                .toList();
        List<RuleInstance> finalGradeFrom = request.finalGradeFrom().stream().map(this::toInstance).toList();
        return new GradingRule(request.name(), conditions, request.outcome(), finalGradeFrom);
    }

    private RuleCondition toCondition(GradingRuleRequest request, int index, RuleInstance instance) {
        RuleConditionDto condition = request.conditions().get(index);
        Connector connector = index == 0 ? Connector.AND : request.connector();
        return new RuleCondition(connector, instance, condition.operator(), condition.threshold());
    }

    private GradingRule toRule(GradingRuleEntity rule) {
        List<RuleCondition> conditions = rule.getConditions().stream().map(this::toCondition).toList();
        List<RuleInstance> finalGradeFrom = rule.getFinalGradeFrom().stream().map(PersistedRuleInstance::toRuleInstance).toList();
        return new GradingRule(rule.getName(), conditions, rule.getResult(), finalGradeFrom);
    }

    private RuleCondition toCondition(GradingRuleConditionEntity condition) {
        Connector connector = condition.getPosition() == 1 ? Connector.AND : condition.getRule().getConnector();
        return new RuleCondition(connector, condition.getInstance().toRuleInstance(), condition.getOperator(), condition.getThreshold());
    }

    private GradingRuleEntity toRuleEntity(GradingRule rule) {
        List<GradingRuleConditionEntity> conditions = rule.conditions().stream().map(GradingRuleConditionEntity::of).toList();
        List<PersistedRuleInstance> finalGradeFrom = rule.finalGradeFrom().stream().map(PersistedRuleInstance::of).toList();
        return GradingRuleEntity.of(rule.name(), rule.outcome(), connectorOf(rule), conditions, finalGradeFrom);
    }

    private Connector connectorOf(GradingRule rule) {
        if (rule.conditions().size() < 2) {
            return Connector.AND;
        }
        return rule.conditions().get(1).connector();
    }

    private RuleInstance toInstance(RuleInstanceDto instance) {
        boolean isBase = instance.kind() == RuleInstanceKind.EXAM || instance.kind() == RuleInstanceKind.COURSEWORK;
        return new RuleInstance(instance.kind(), isBase ? instance.number() : 0);
    }

    private GradingRuleSetVersionResponse toVersionResponse(GradingRuleSetVersionEntity version) {
        List<GradingRuleResponse> rules = version.getRules().stream().map(this::toRuleResponse).toList();
        return new GradingRuleSetVersionResponse(
                version.getNumber(), version.getState(), version.getPublishedAt(), version.getPublishedById(),
                version.getValidFromCycleId(), rules);
    }

    private GradingRuleResponse toRuleResponse(GradingRuleEntity rule) {
        List<RuleConditionDto> conditions = rule.getConditions().stream().map(this::toConditionDto).toList();
        List<RuleInstanceDto> finalGradeFrom = rule.getFinalGradeFrom().stream().map(this::toInstanceDto).toList();
        return new GradingRuleResponse(
                rule.getPosition(), rule.getName(), rule.getConnector(), rule.getResult(), rule.isOtherwise(), conditions, finalGradeFrom);
    }

    private RuleConditionDto toConditionDto(GradingRuleConditionEntity condition) {
        return new RuleConditionDto(toInstanceDto(condition.getInstance()), condition.getOperator(), condition.getThreshold());
    }

    private RuleInstanceDto toInstanceDto(PersistedRuleInstance instance) {
        return new RuleInstanceDto(instance.getKind(), instance.getNumber());
    }
}
