package com.red_escuela.backend.billing.configuration.dto;

import com.red_escuela.backend.billing.configuration.domain.ExamRightRule;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationVersion;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationVersionStatus;

import org.springframework.lang.Nullable;

import java.time.LocalDate;
import java.util.Map;

public record ExamRightRuleVersionResponse(Long id, ConfigurationVersionStatus status, LocalDate effectiveFrom, String changeReason,
                                                        boolean directPublication, Long proposedById, @Nullable String proposedByName, Long decidedById, @Nullable String decidedByName,
                                                        String decisionReason,
                                                        ExamRightRuleValues values) {

    public static ExamRightRuleVersionResponse from(ConfigurationVersion version, Map<Long, String> authorNames) {
        return new ExamRightRuleVersionResponse(version.getId(), version.getStatus(), version.getEffectiveFrom(), version.getChangeReason(),
                version.isDirectPublication(), version.getProposedById(), nameOf(authorNames, version.getProposedById()),
                version.getDecidedById(), nameOf(authorNames, version.getDecidedById()), version.getDecisionReason(),
                ExamRightRuleValues.from((ExamRightRule) version.values()));
    }

    private static String nameOf(Map<Long, String> authorNames, Long personId) {
        return personId == null ? null : authorNames.get(personId);
    }
}
