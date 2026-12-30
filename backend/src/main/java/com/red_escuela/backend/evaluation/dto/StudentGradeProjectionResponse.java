package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.domain.GradeProjection;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

public record StudentGradeProjectionResponse(
        GradeProjection.State state, boolean hasFinal, int courseworkCount, List<Goal> goals) {

    public static StudentGradeProjectionResponse from(GradeProjection view) {
        return new StudentGradeProjectionResponse(
                view.state(), view.hasFinal(), view.courseworkCount(), view.goals().stream().map(Goal::from).toList());
    }

    @Schema(name = "StudentGradeProjectionGoal")
    public record Goal(GradeProjection.GoalKind kind, boolean reachable,
                       List<Requirement> requirements, List<Evaluation> blockedBy) {

        static Goal from(GradeProjection.Goal goal) {
            return new Goal(goal.kind(), goal.reachable(),
                    goal.requirements().stream().map(Requirement::from).toList(),
                    goal.blockedBy().stream().map(Evaluation::from).toList());
        }
    }

    @Schema(name = "StudentGradeProjectionRequirement")
    public record Requirement(GradeProjection.EvaluationKind kind, int sequence, BigDecimal minimumScore) {

        static Requirement from(GradeProjection.Requirement requirement) {
            return new Requirement(requirement.evaluation().kind(), requirement.evaluation().sequence(),
                    requirement.minimumScore().value());
        }
    }

    @Schema(name = "StudentGradeProjectionEvaluation")
    public record Evaluation(GradeProjection.EvaluationKind kind, int sequence) {

        static Evaluation from(GradeProjection.Evaluation evaluation) {
            return new Evaluation(evaluation.kind(), evaluation.sequence());
        }
    }
}
