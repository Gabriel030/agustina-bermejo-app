package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetHasNoDraftException;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class GradingRuleSetPublisher {

    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;
    private final GradingRuleSetAuditor auditor;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public GradingRuleSetPublisher(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper, GradingRuleSetAuditor auditor,
                                   CurrentActorFinder currentActorFinder, Clock clock) {
        this.keeper = keeper;
        this.mapper = mapper;
        this.auditor = auditor;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public GradingRuleSetDetailResponse publish(Long ruleSetId) {
        GradingRuleSetEntity ruleSet = keeper.findEditable(ruleSetId);
        GradingRuleSetVersionEntity draft = ruleSet.draftVersion().orElseThrow(() -> GradingRuleSetHasNoDraftException.of(ruleSetId));
        mapper.toRuleSet(draft).validateAgainstMaximumShape();
        String before = auditor.describeStatus(ruleSet);
        ruleSet.publishDraft(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        GradingRuleSetEntity saved = keeper.saveChanges(ruleSet);
        auditor.recordPublished(saved, before);
        return mapper.toDetailResponse(saved);
    }
}
