package com.red_escuela.backend.enrollment.policy;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public record TransitionAssessment(TransitionVerdict verdict, Set<TransitionCategory> categories) {

    public static TransitionAssessment of(TransitionVerdict verdict, Set<TransitionCategory> categories) {
        return new TransitionAssessment(verdict, categories.isEmpty() ? EnumSet.noneOf(TransitionCategory.class) : EnumSet.copyOf(categories));
    }

    public Optional<TransitionCategory> principal() {
        return categories.stream().min(Comparator.naturalOrder());
    }
}
