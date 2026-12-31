package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record CatalogStudyPlanEntry(@Schema(nullable = true) Integer year, @Schema(nullable = true) Integer term, String subject, @Schema(nullable = true) Integer hours, List<String> requires) {
}
