package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class GradingRuleSetCopier {

    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;
    private final GradingRuleSetAuditor auditor;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public GradingRuleSetCopier(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper, GradingRuleSetAuditor auditor,
                                CurrentActorFinder currentActorFinder, Clock clock) {
        this.keeper = keeper;
        this.mapper = mapper;
        this.auditor = auditor;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public GradingRuleSetDetailResponse copy(Long ruleSetId) {
        GradingRuleSetEntity original = keeper.findRequired(ruleSetId);
        GradingRuleSetEntity copy = GradingRuleSetEntity.copyOf(original, currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        GradingRuleSetEntity saved = keeper.saveChanges(copy);
        auditor.recordCopied(saved, ruleSetId);
        return mapper.toDetailResponse(saved);
    }
}
