package com.red_escuela.backend.enrollment.policy;

import java.util.Optional;

public record PendingSubjectView(Long subjectId, String subjectName, PendingState state,
                                 PendingAvailability availability) {

    public static PendingSubjectView settled(Long subjectId, String subjectName, PendingState state) {
        return new PendingSubjectView(subjectId, subjectName, state, null);
    }

    public static PendingSubjectView required(Long subjectId, String subjectName, PendingState state,
                                              PendingAvailability availability) {
        return new PendingSubjectView(subjectId, subjectName, state, availability);
    }

    public Optional<PendingAvailability> availabilityIfRequired() {
        return Optional.ofNullable(availability);
    }
}
