package com.red_escuela.backend.academicrecord.dto;

import com.red_escuela.backend.evaluation.api.EvaluationDateView;
import com.red_escuela.backend.evaluation.api.SectionEvaluationDatesView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record StudentEvaluationDatesResponse(boolean published, List<Item> dates) {

    public static StudentEvaluationDatesResponse from(SectionEvaluationDatesView view) {
        return new StudentEvaluationDatesResponse(view.published(), view.dates().stream().map(Item::from).toList());
    }

    @Schema(name = "StudentEvaluationDateItem")
    public record Item(String kind, int sequence, String label,
                       @Schema(nullable = true) LocalDate date) {

        static Item from(EvaluationDateView view) {
            return new Item(view.kind(), view.sequence(), EvaluationLabels.of(view), view.date());
        }
    }
}
