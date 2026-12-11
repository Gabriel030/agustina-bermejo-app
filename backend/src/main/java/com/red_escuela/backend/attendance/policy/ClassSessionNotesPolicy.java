package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.exception.ClassSessionObservationsTooLongException;
import com.red_escuela.backend.attendance.exception.ClassSessionTopicTooLongException;

public class ClassSessionNotesPolicy {

    public static final int MAX_TOPIC_LENGTH = 1000;
    public static final int MAX_OBSERVATIONS_LENGTH = 500;

    public void requireWithinLimits(String topic, String observations) {
        if (topic != null && topic.length() > MAX_TOPIC_LENGTH) {
            throw new ClassSessionTopicTooLongException(MAX_TOPIC_LENGTH);
        }
        if (observations != null && observations.length() > MAX_OBSERVATIONS_LENGTH) {
            throw new ClassSessionObservationsTooLongException(MAX_OBSERVATIONS_LENGTH);
        }
    }
}
