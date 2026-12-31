package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.shared.domain.Grade;

import java.util.List;

public record GradeProjection(State state, boolean hasFinal, int courseworkCount, List<Goal> goals) {

    public enum State {
        NOT_APPLICABLE, NO_DATA, PROJECTED
    }

    public enum GoalKind {
        PROMOTION, REGULARITY, APPROVAL
    }

    public enum EvaluationKind {
        EXAM, TP
    }

    public record Goal(GoalKind kind, boolean reachable, List<Requirement> requirements, List<Evaluation> blockedBy) {
    }

    public record Requirement(Evaluation evaluation, Grade minimumScore) {
    }

    public record Evaluation(EvaluationKind kind, int sequence) {
    }

    public static GradeProjection notApplicable() {
        return new GradeProjection(State.NOT_APPLICABLE, false, 0, List.of());
    }

    public static GradeProjection noData() {
        return new GradeProjection(State.NO_DATA, false, 0, List.of());
    }
}
