package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.GradingRuleSetAssignmentPort;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetNotPublishedException;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradingRuleSetAssignmentPortAdapter implements GradingRuleSetAssignmentPort {

    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;

    public GradingRuleSetAssignmentPortAdapter(GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper) {
        this.keeper = keeper;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public void requireAssignable(Long gradingRuleSetId) {
        GradingRuleSetEntity ruleSet = keeper.findEditable(gradingRuleSetId);
        if (!ruleSet.hasPublishedVersion()) {
            throw GradingRuleSetNotPublishedException.of(gradingRuleSetId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean fitsEvaluationShape(Long gradingRuleSetId, int examCount, int courseworkCount) {
        GradingRuleSetVersionEntity published = keeper.findRequired(gradingRuleSetId).latestPublishedVersion()
                .orElseThrow(() -> GradingRuleSetNotPublishedException.of(gradingRuleSetId));
        try {
            mapper.toRuleSet(published).validateAgainst(examCount, courseworkCount);
            return true;
        } catch (InvalidGradingRuleSetException e) {
            return false;
        }
    }
}
