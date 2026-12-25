package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.SaveGradingRuleSetDraftRequest;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRevisionMismatchException;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class GradingRuleSetDraftSaver {

    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;
    private final GradingRuleSetAuditor auditor;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public GradingRuleSetDraftSaver(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper, GradingRuleSetAuditor auditor,
                                    CurrentActorFinder currentActorFinder, Clock clock) {
        this.keeper = keeper;
        this.mapper = mapper;
        this.auditor = auditor;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public GradingRuleSetDetailResponse save(Long ruleSetId, SaveGradingRuleSetDraftRequest request) {
        GradingRuleSetEntity ruleSet = keeper.findRequired(ruleSetId);
        if (!ruleSet.getRevision().equals(request.revision())) {
            throw GradingRuleSetRevisionMismatchException.of(ruleSetId);
        }
        GradingRuleSet rules = mapper.toRuleSet(request.rules());
        rules.validateAgainstMaximumShape();
        String before = auditor.describeDraft(ruleSet);
        ruleSet.replaceDraft(request.name(), mapper.toRuleEntities(rules), currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        GradingRuleSetEntity saved = keeper.saveChanges(ruleSet);
        auditor.recordDraftSaved(saved, before);
        return mapper.toDetailResponse(saved);
    }
}
