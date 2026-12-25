package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;

@Component
public class GradingRuleSetAssignmentAuditor {

    private final AuditTrail auditTrail;

    public GradingRuleSetAssignmentAuditor(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    public void recordChange(AuditEntityType entityType, Long entityId, Long previousGradingRuleSetId, Long gradingRuleSetId) {
        auditTrail.record(new AuditRecord(AuditAction.GRADING_RULE_SET_ASSIGNMENT_CHANGED, entityType, entityId,
                snapshotOf(previousGradingRuleSetId), snapshotOf(gradingRuleSetId), null));
    }

    private String snapshotOf(Long gradingRuleSetId) {
        return "{\"gradingRuleSetId\":" + gradingRuleSetId + "}";
    }
}
