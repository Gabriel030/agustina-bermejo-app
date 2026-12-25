package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.SaveGradingRuleSetDraftRequest;

public record SaveGradingRuleSetDraftCommand(Long ruleSetId, SaveGradingRuleSetDraftRequest request) {
}
