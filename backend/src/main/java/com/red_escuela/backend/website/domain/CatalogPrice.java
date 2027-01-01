package com.red_escuela.backend.website.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.shared.domain.Money;

public record CatalogPrice(@Schema(nullable = true) Money installment, @Schema(nullable = true) Money enrollmentFee) {
}
