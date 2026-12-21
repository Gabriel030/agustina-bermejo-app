package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.exception.ClassSessionCorrectionReasonInvalidException;
import com.red_escuela.backend.attendance.exception.ClassSessionCorrectionReasonRequiredException;
import com.red_escuela.backend.attendance.exception.ClassSessionObservationsTooLongException;
import com.red_escuela.backend.attendance.exception.ClassSessionTopicTooLongException;

public class ClassSessionNotesPolicy {

    public static final int MAX_TOPIC_LENGTH = 1000;
    public static final int MAX_OBSERVATIONS_LENGTH = 500;
    public static final int MIN_CORRECTION_REASON_LENGTH = 10;
    public static final int MAX_CORRECTION_REASON_LENGTH = 500;

    public void requireWithinLimits(String topic, String observations) {
        if (topic != null && topic.length() > MAX_TOPIC_LENGTH) {
            throw new ClassSessionTopicTooLongException(MAX_TOPIC_LENGTH);
        }
        if (observations != null && observations.length() > MAX_OBSERVATIONS_LENGTH) {
            throw new ClassSessionObservationsTooLongException(MAX_OBSERVATIONS_LENGTH);
        }
    }

    public String requireCorrectionReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ClassSessionCorrectionReasonRequiredException();
        }
        String trimmed = reason.trim();
        if (trimmed.length() < MIN_CORRECTION_REASON_LENGTH || trimmed.length() > MAX_CORRECTION_REASON_LENGTH) {
            throw new ClassSessionCorrectionReasonInvalidException(MIN_CORRECTION_REASON_LENGTH, MAX_CORRECTION_REASON_LENGTH);
        }
        return trimmed;
    }
}
