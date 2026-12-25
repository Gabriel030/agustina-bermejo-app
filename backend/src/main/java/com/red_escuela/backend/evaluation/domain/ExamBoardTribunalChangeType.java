package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.entity.ExamBoardAuditAction;

import java.util.Arrays;
import java.util.Optional;

public enum ExamBoardTribunalChangeType {
    PRESIDENT_ASSIGNED(ExamBoardAuditAction.TRIBUNAL_PRESIDENT_ASSIGNED),
    PRESIDENT_REPLACED(ExamBoardAuditAction.TRIBUNAL_PRESIDENT_REPLACED),
    MEMBER_ADDED(ExamBoardAuditAction.TRIBUNAL_MEMBER_ADDED),
    MEMBER_REPLACED(ExamBoardAuditAction.TRIBUNAL_MEMBER_REPLACED),
    MEMBER_REMOVED(ExamBoardAuditAction.TRIBUNAL_MEMBER_REMOVED);

    private final ExamBoardAuditAction auditAction;

    ExamBoardTribunalChangeType(ExamBoardAuditAction auditAction) {
        this.auditAction = auditAction;
    }

    public ExamBoardAuditAction auditAction() {
        return auditAction;
    }

    public static Optional<ExamBoardTribunalChangeType> of(ExamBoardAuditAction auditAction) {
        return Arrays.stream(values())
                .filter(type -> type.auditAction == auditAction)
                .findFirst();
    }
}
