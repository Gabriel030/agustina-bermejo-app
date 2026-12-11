package com.red_escuela.backend.evaluation.dto;

import java.util.List;

public record TeacherSectionsSummaryResponse(long currentCount, long historyCount, long attentionCount, List<String> careers) {
}
