package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetNotFoundException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRetiredException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRevisionMismatchException;
import com.red_escuela.backend.evaluation.repository.GradingRuleSetRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
public class GradingRuleSetKeeper {

    private final GradingRuleSetRepository repository;

    public GradingRuleSetKeeper(GradingRuleSetRepository repository) {
        this.repository = repository;
    }

    public GradingRuleSetEntity findRequired(Long ruleSetId) {
        return repository.findById(ruleSetId).orElseThrow(() -> GradingRuleSetNotFoundException.of(ruleSetId));
    }

    public GradingRuleSetEntity findEditable(Long ruleSetId) {
        GradingRuleSetEntity ruleSet = findRequired(ruleSetId);
        if (ruleSet.isRetired()) {
            throw GradingRuleSetRetiredException.of(ruleSetId);
        }
        return ruleSet;
    }

    public GradingRuleSetEntity saveChanges(GradingRuleSetEntity ruleSet) {
        try {
            return repository.saveAndFlush(ruleSet);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw GradingRuleSetRevisionMismatchException.of(ruleSet.getId(), e);
        }
    }
}
