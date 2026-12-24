package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.DebtBlockSettingRequest;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.exception.SubjectDebtBlockChangeForbiddenException;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SubjectDebtBlockChanger {

    private static final String CHANGE_PERMISSION = "billing.change_debt_block_rules";

    private final PermissionGate permissionGate;
    private final AuditTrail auditTrail;

    public SubjectDebtBlockChanger(PermissionGate permissionGate, AuditTrail auditTrail) {
        this.permissionGate = permissionGate;
        this.auditTrail = auditTrail;
    }

    Optional<String> changeSubjectDebtBlock(Subject subject, DebtBlockSettingRequest enrollment, DebtBlockSettingRequest finalExam) {
        DebtBlockOverride newEnrollment = enrollment == null ? subject.enrollmentDebtBlock() : enrollment.toOverride();
        DebtBlockOverride newFinal = finalExam == null ? subject.finalDebtBlock() : finalExam.toOverride();
        if (newEnrollment.equals(subject.enrollmentDebtBlock()) && newFinal.equals(subject.finalDebtBlock())) {
            return Optional.empty();
        }
        if (!permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), CHANGE_PERMISSION)) {
            throw new SubjectDebtBlockChangeForbiddenException();
        }
        String previous = snapshotOf(subject);
        subject.changeEnrollmentDebtBlock(newEnrollment);
        subject.changeFinalDebtBlock(newFinal);
        return Optional.of(previous);
    }

    void recordSubjectDebtBlockChange(Subject subject, String previous) {
        recordSubjectDebtBlockChange(subject, previous, null);
    }

    void recordSubjectDebtBlockChange(Subject subject, String previous, String reason) {
        auditTrail.record(new AuditRecord(AuditAction.SUBJECT_DEBT_BLOCK_CHANGED, AuditEntityType.SUBJECT, subject.getId(),
                previous, snapshotOf(subject), reason));
    }

    private String snapshotOf(Subject subject) {
        return "{\"enrollment\":" + snapshotOf(subject.enrollmentDebtBlock()) + ",\"finalExam\":" + snapshotOf(subject.finalDebtBlock()) + "}";
    }

    private String snapshotOf(DebtBlockOverride override) {
        return "{\"mode\":\"" + override.mode() + "\",\"cap\":" + override.cap() + "}";
    }
}
