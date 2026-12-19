package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.exception.TeacherJustificationReasonRequiredException;
import com.red_escuela.backend.attendance.exception.TeacherJustificationReasonTooLongException;

public class TeacherAttendanceNotes {

    public static final int MAX_REASON_LENGTH = 500;

    public String normalizedReason(TeacherAttendanceStatus status, String reason) {
        String trimmed = reason == null ? null : reason.trim();
        if (status != TeacherAttendanceStatus.JUSTIFIED) {
            return null;
        }
        if (trimmed == null || trimmed.isEmpty()) {
            throw new TeacherJustificationReasonRequiredException();
        }
        if (trimmed.length() > MAX_REASON_LENGTH) {
            throw new TeacherJustificationReasonTooLongException(MAX_REASON_LENGTH);
        }
        return trimmed;
    }
}
