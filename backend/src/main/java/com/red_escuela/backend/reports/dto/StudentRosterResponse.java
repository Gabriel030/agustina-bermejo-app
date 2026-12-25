package com.red_escuela.backend.reports.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record StudentRosterResponse(List<Row> items, int page, int size, long totalElements) {

    @Schema(name = "StudentRosterRow")
    public record Row(Long enrollmentId, Long studentId, String lastname, String name, String documentNumber,
                      String cohortCode, Integer entryYear, String condition, int activeSubjectCount) {
    }
}
