package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;

@Component
public class GradingRuleSetAuditor {

    private static final int MAX_VALUE_LENGTH = 100;
    private static final String NO_DRAFT = "sin borrador";

    private final AuditTrail auditTrail;

    public GradingRuleSetAuditor(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    public String describeDraft(GradingRuleSetEntity ruleSet) {
        return ruleSet.draftVersion()
                .map(draft -> "v%d borrador, %d reglas, «%s»".formatted(draft.getNumber(), draft.getRules().size(), ruleSet.getName()))
                .map(GradingRuleSetAuditor::fit)
                .orElse(NO_DRAFT);
    }

    public String describeStatus(GradingRuleSetEntity ruleSet) {
        return fit("estado %s, %s".formatted(ruleSet.getStatus(), describeDraft(ruleSet)));
    }

    public void recordCreated(GradingRuleSetEntity ruleSet, String source) {
        record(AuditAction.GRADING_RULE_SET_CREATED, ruleSet, null, fit("%s, «%s»".formatted(source, ruleSet.getName())));
    }

    public void recordDraftSaved(GradingRuleSetEntity ruleSet, String before) {
        record(AuditAction.GRADING_RULE_SET_DRAFT_SAVED, ruleSet, before, describeDraft(ruleSet));
    }

    public void recordPublished(GradingRuleSetEntity ruleSet, String before) {
        record(AuditAction.GRADING_RULE_SET_PUBLISHED, ruleSet, before, describeStatus(ruleSet));
    }

    public void recordCopied(GradingRuleSetEntity copy, Long originalId) {
        record(AuditAction.GRADING_RULE_SET_COPIED, copy, "copia del conjunto " + originalId, describeDraft(copy));
    }

    public void recordRetired(GradingRuleSetEntity ruleSet, String before) {
        record(AuditAction.GRADING_RULE_SET_RETIRED, ruleSet, before, describeStatus(ruleSet));
    }

    private void record(AuditAction action, GradingRuleSetEntity ruleSet, String before, String after) {
        auditTrail.record(new AuditRecord(action, AuditEntityType.GRADING_RULE_SET, ruleSet.getId(), before, after, null));
    }

    private static String fit(String value) {
        return value.length() <= MAX_VALUE_LENGTH ? value : value.substring(0, MAX_VALUE_LENGTH);
    }
}
