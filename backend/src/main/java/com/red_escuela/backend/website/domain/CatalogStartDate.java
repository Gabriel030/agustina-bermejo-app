package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record CatalogStartDate(LocalDate date, @Schema(nullable = true) LocalDate endDate, @Schema(nullable = true) String schedule) {
}
