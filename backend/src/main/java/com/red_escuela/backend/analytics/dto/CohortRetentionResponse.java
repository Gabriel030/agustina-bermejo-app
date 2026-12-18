package com.red_escuela.backend.analytics.dto;

import java.util.List;

public record CohortRetentionResponse(List<CohortRetentionItemResponse> cohorts) {
}
