package com.red_escuela.backend.enrollment.policy;

public record PendingHistoryEntry(Long subjectId, String subjectName, PrerequisiteStanding standing) {
}
