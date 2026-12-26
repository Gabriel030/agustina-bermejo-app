package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetVersionResponse;
import com.red_escuela.backend.evaluation.dto.RuleConditionDto;
import com.red_escuela.backend.evaluation.dto.RuleInstanceDto;
import com.red_escuela.backend.evaluation.entity.GradingRuleConditionEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import com.red_escuela.backend.evaluation.entity.PersistedRuleInstance;
import com.red_escuela.backend.evaluation.rules.AttendanceCondition;
import com.red_escuela.backend.evaluation.rules.AttendanceRule;
import com.red_escuela.backend.evaluation.rules.AttendanceRuleSet;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.DefaultAttendanceRuleSet;
import com.red_escuela.backend.evaluation.rules.DefaultGradingRuleSet;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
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
    public static final String ATTENDANCE_SYSTEM_DEFAULT_NAME = "Plantilla de asistencia del sistema";

    public GradingRuleSet toRuleSet(List<GradingRuleRequest> requests) {
        return new GradingRuleSet(requests.stream().map(this::toRule).toList());
    }

    public List<GradingRuleEntity> toValidatedRuleEntities(GradingRuleFamily family, List<GradingRuleRequest> requests) {
        if (family == GradingRuleFamily.ATTENDANCE) {
            return toAttendanceRuleEntities(toAttendanceRuleSet(requests));
        }
        GradingRuleSet ruleSet = toRuleSet(requests);
        ruleSet.validateAgainstMaximumShape();
        return toRuleEntities(ruleSet);
    }

    public void validateForPublishing(GradingRuleFamily family, GradingRuleSetVersionEntity version) {
        if (family == GradingRuleFamily.ATTENDANCE) {
            toAttendanceRuleSet(version);
            return;
        }
        toRuleSet(version).validateAgainstMaximumShape();
    }

    public List<GradingRuleEntity> systemTemplateEntities(GradingRuleFamily family) {
        if (family == GradingRuleFamily.ATTENDANCE) {
            return toAttendanceRuleEntities(DefaultAttendanceRuleSet.systemTemplate());
        }
        return toRuleEntities(DefaultGradingRuleSet.systemTemplate());
    }

    public AttendanceRuleSet toAttendanceRuleSet(List<GradingRuleRequest> requests) {
        return new AttendanceRuleSet(requests.stream().map(this::toAttendanceRule).toList());
    }

    public AttendanceRuleSet toAttendanceRuleSet(GradingRuleSetVersionEntity version) {
        return new AttendanceRuleSet(version.getRules().stream().map(this::toAttendanceRule).toList());
    }

    public List<GradingRuleEntity> toAttendanceRuleEntities(AttendanceRuleSet ruleSet) {
        return ruleSet.rules().stream().map(this::toAttendanceRuleEntity).toList();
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
                ruleSet.getUpdatedById(),
                ruleSet.getFamily());
    }

    public GradingRuleSetSummaryResponse systemDefaultSummary(GradingRuleFamily family) {
        String name = family == GradingRuleFamily.ATTENDANCE ? ATTENDANCE_SYSTEM_DEFAULT_NAME : SYSTEM_DEFAULT_NAME;
        return new GradingRuleSetSummaryResponse(null, name, true, GradingRuleSetStatus.ACTIVE, 1, null, null, null, family);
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
        if (condition.threshold() == null || condition.thresholdPercent() != null) {
            throw InvalidGradingRuleSetException.invalidThreshold(request.name());
        }
        return new RuleCondition(connector, instance, condition.operator(), condition.threshold());
    }

    private AttendanceRule toAttendanceRule(GradingRuleRequest request) {
        List<AttendanceCondition> conditions = IntStream.range(0, request.conditions().size())
                .mapToObj(index -> toAttendanceCondition(request, index))
                .toList();
        return new AttendanceRule(request.name(), conditions, request.outcome());
    }

    private AttendanceCondition toAttendanceCondition(GradingRuleRequest request, int index) {
        RuleConditionDto condition = request.conditions().get(index);
        if (condition.thresholdPercent() == null || condition.threshold() != null) {
            throw InvalidGradingRuleSetException.invalidThreshold(request.name());
        }
        Connector connector = index == 0 ? Connector.AND : request.connector();
        return new AttendanceCondition(connector, condition.instance().kind(), condition.operator(), condition.thresholdPercent());
    }

    private AttendanceRule toAttendanceRule(GradingRuleEntity rule) {
        List<AttendanceCondition> conditions = rule.getConditions().stream().map(this::toAttendanceCondition).toList();
        return new AttendanceRule(rule.getName(), conditions, rule.getResult());
    }

    private AttendanceCondition toAttendanceCondition(GradingRuleConditionEntity condition) {
        Connector connector = condition.getPosition() == 1 ? Connector.AND : condition.getRule().getConnector();
        return new AttendanceCondition(connector, condition.getInstance().getKind(), condition.getOperator(), condition.getPercentThreshold());
    }

    private GradingRuleEntity toAttendanceRuleEntity(AttendanceRule rule) {
        List<GradingRuleConditionEntity> conditions = rule.conditions().stream().map(GradingRuleConditionEntity::of).toList();
        Connector connector = rule.conditions().size() < 2 ? Connector.AND : rule.conditions().get(1).connector();
        return GradingRuleEntity.of(rule.name(), rule.outcome(), connector, conditions, List.of());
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
        return new RuleConditionDto(
                toInstanceDto(condition.getInstance()), condition.getOperator(), condition.getThreshold(), condition.getPercentThreshold());
    }

    private RuleInstanceDto toInstanceDto(PersistedRuleInstance instance) {
        return new RuleInstanceDto(instance.getKind(), instance.getNumber());
    }
}
