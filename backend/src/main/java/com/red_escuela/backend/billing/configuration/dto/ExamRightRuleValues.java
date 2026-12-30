package com.red_escuela.backend.billing.configuration.dto;

import com.red_escuela.backend.billing.configuration.domain.ExamRightRule;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ExamRightRuleValues(@NotNull Boolean issuanceEnabled, @NotNull @Min(0) @Max(ExamRightRule.MAX_FREE_MONTHS) Integer freeMonths) {

    public ExamRightRule toRule() {
        return new ExamRightRule(issuanceEnabled, freeMonths);
    }

    public static ExamRightRuleValues from(ExamRightRule rule) {
        return new ExamRightRuleValues(rule.issuanceEnabled(), rule.freeMonths());
    }
}
