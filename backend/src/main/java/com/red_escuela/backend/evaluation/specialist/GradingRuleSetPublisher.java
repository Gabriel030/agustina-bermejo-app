package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.TermPeriodFinder;
import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetHasNoDraftException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetNoUpcomingCycleException;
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
    private final TermPeriodFinder termPeriodFinder;
    private final Clock clock;

    public GradingRuleSetPublisher(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper, GradingRuleSetAuditor auditor,
                                   CurrentActorFinder currentActorFinder, TermPeriodFinder termPeriodFinder, Clock clock) {
        this.keeper = keeper;
        this.mapper = mapper;
        this.auditor = auditor;
        this.currentActorFinder = currentActorFinder;
        this.termPeriodFinder = termPeriodFinder;
        this.clock = clock;
    }

    @Transactional
    public GradingRuleSetDetailResponse publish(Long ruleSetId) {
        GradingRuleSetEntity ruleSet = keeper.findEditable(ruleSetId);
        GradingRuleSetVersionEntity draft = ruleSet.draftVersion().orElseThrow(() -> GradingRuleSetHasNoDraftException.of(ruleSetId));
        mapper.validateForPublishing(ruleSet.getFamily(), draft);
        String before = auditor.describeStatus(ruleSet);
        LocalDateTime now = LocalDateTime.now(clock);
        Long validFromCycleId = validFromCycleIdOf(ruleSet, now);
        ruleSet.publishDraft(currentActorFinder.currentPersonId(), now, validFromCycleId);
        GradingRuleSetEntity saved = keeper.saveChanges(ruleSet);
        auditor.recordPublished(saved, before);
        return mapper.toDetailResponse(saved);
    }

    private Long validFromCycleIdOf(GradingRuleSetEntity ruleSet, LocalDateTime now) {
        if (!ruleSet.hasPublishedVersion()) {
            return null;
        }
        return termPeriodFinder.findNextTermStartingAfter(now)
                .map(TermPeriodView::termId)
                .orElseThrow(() -> GradingRuleSetNoUpcomingCycleException.of(ruleSet.getId()));
    }
}
