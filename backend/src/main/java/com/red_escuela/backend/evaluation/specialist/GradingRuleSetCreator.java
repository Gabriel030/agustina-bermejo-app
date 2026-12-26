package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.CreateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class GradingRuleSetCreator {

    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;
    private final GradingRuleSetAuditor auditor;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public GradingRuleSetCreator(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper, GradingRuleSetAuditor auditor,
                                 CurrentActorFinder currentActorFinder, Clock clock) {
        this.keeper = keeper;
        this.mapper = mapper;
        this.auditor = auditor;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public GradingRuleSetDetailResponse create(CreateGradingRuleSetRequest request) {
        boolean fromSystemDefault = Boolean.TRUE.equals(request.fromSystemDefault());
        if (fromSystemDefault && request.copyOf() != null) {
            throw InvalidGradingRuleSetException.conflictingSources();
        }
        GradingRuleFamily family = familyOf(request);
        List<GradingRuleEntity> rules = rulesFor(request, family, fromSystemDefault);
        GradingRuleSetEntity ruleSet = GradingRuleSetEntity.createDraft(
                request.name(), family, rules, currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        GradingRuleSetEntity saved = keeper.saveChanges(ruleSet);
        auditor.recordCreated(saved, sourceOf(request, fromSystemDefault));
        return mapper.toDetailResponse(saved);
    }

    private GradingRuleFamily familyOf(CreateGradingRuleSetRequest request) {
        GradingRuleFamily requested = Optional.ofNullable(request.family()).orElse(GradingRuleFamily.GRADES);
        if (request.copyOf() == null) {
            return requested;
        }
        GradingRuleFamily originalFamily = keeper.findRequired(request.copyOf()).getFamily();
        if (request.family() != null && request.family() != originalFamily) {
            throw InvalidGradingRuleSetException.familyMismatch(originalFamily == GradingRuleFamily.ATTENDANCE ? "de asistencia" : "de notas");
        }
        return originalFamily;
    }

    private List<GradingRuleEntity> rulesFor(CreateGradingRuleSetRequest request, GradingRuleFamily family, boolean fromSystemDefault) {
        if (request.copyOf() != null) {
            return keeper.findRequired(request.copyOf()).latestVersion().copyRules();
        }
        if (fromSystemDefault) {
            return mapper.systemTemplateEntities(family);
        }
        return List.of();
    }

    private static String sourceOf(CreateGradingRuleSetRequest request, boolean fromSystemDefault) {
        if (request.copyOf() != null) {
            return "copia del conjunto " + request.copyOf();
        }
        return fromSystemDefault ? "desde la plantilla del sistema" : "desde cero";
    }
}
