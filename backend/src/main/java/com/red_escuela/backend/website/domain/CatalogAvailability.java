package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
public record CatalogAvailability(CatalogAvailabilityStatus status, @Schema(nullable = true) Integer remainingPlaces) {
}
