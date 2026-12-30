package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackAuditRecorder {

    private static final long EXPORT_ENTITY_ID = 0L;

    private final AuditTrail auditTrail;

    public PlatformFeedbackAuditRecorder(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    public void recordStatusChange(UUID feedbackId, PlatformFeedbackStatus from, PlatformFeedbackStatus to) {
        auditTrail.record(new AuditRecord(AuditAction.PLATFORM_FEEDBACK_STATUS_CHANGED, AuditEntityType.PLATFORM_FEEDBACK,
                auditEntityIdOf(feedbackId), feedbackId.toString(), from.name() + ">" + to.name(), null));
    }

    public void recordNoteAdded(UUID feedbackId, UUID noteId) {
        auditTrail.record(new AuditRecord(AuditAction.PLATFORM_FEEDBACK_NOTE_ADDED, AuditEntityType.PLATFORM_FEEDBACK,
                auditEntityIdOf(feedbackId), feedbackId.toString(), noteId.toString(), null));
    }

    public void recordExport(int rows) {
        auditTrail.record(new AuditRecord(AuditAction.PLATFORM_FEEDBACK_EXPORTED, AuditEntityType.PLATFORM_FEEDBACK,
                EXPORT_ENTITY_ID, null, "rows=" + rows, null));
    }

    private static long auditEntityIdOf(UUID feedbackId) {
        return feedbackId.getLeastSignificantBits() & Long.MAX_VALUE;
    }
}
