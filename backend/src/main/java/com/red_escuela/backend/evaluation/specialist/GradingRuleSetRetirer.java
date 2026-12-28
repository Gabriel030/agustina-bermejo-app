package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class GradingRuleSetRetirer {

    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;
    private final GradingRuleSetAuditor auditor;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public GradingRuleSetRetirer(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper, GradingRuleSetAuditor auditor,
                                 CurrentActorFinder currentActorFinder, Clock clock) {
        this.keeper = keeper;
        this.mapper = mapper;
        this.auditor = auditor;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public GradingRuleSetDetailResponse retire(Long ruleSetId) {
        GradingRuleSetEntity ruleSet = keeper.findEditable(ruleSetId);
        String before = auditor.describeStatus(ruleSet);
        ruleSet.retire(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        GradingRuleSetEntity saved = keeper.saveChanges(ruleSet);
        auditor.recordRetired(saved, before);
        return mapper.toDetailResponse(saved);
    }
}
