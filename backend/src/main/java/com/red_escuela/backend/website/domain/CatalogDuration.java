package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
public record CatalogDuration(@Schema(nullable = true) Integer months, @Schema(nullable = true) Integer totalHours) {
}
