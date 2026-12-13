package com.red_escuela.backend.reports.dto;

import java.util.List;

public record StatusMatrixResponse(List<Subject> subjects, List<Row> items, int page, int size, long totalElements) {

    public record Subject(Long subjectId, String name, Integer curricularYear, boolean elective) {
    }

    public record Row(Long enrollmentId, Long studentId, String lastname, String name, String documentNumber,
                      String cohortCode, Integer entryYear, List<String> cells, int approvedCount) {
    }
}
