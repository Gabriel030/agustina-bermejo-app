package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.exception.ReinstatementLimitReachedException;
import com.red_escuela.backend.attendance.exception.ReinstatementNotConfiguredException;
import com.red_escuela.backend.attendance.exception.ReinstatementReasonRequiredException;
import com.red_escuela.backend.attendance.exception.ReinstatementReasonTooLongException;

public class ReinstatementPolicy {

    public static final int MAX_REASON_LENGTH = 500;

    public String normalizedReason(String reason) {
        String trimmed = reason == null ? "" : reason.trim();
        if (trimmed.isEmpty()) {
            throw new ReinstatementReasonRequiredException();
        }
        if (trimmed.length() > MAX_REASON_LENGTH) {
            throw new ReinstatementReasonTooLongException(MAX_REASON_LENGTH);
        }
        return trimmed;
    }

    public void requireWithinLimit(Integer limit, long alreadyReinstated) {
        if (limit == null) {
            throw new ReinstatementNotConfiguredException();
        }
        if (alreadyReinstated >= limit) {
            throw new ReinstatementLimitReachedException(limit);
        }
    }
}
