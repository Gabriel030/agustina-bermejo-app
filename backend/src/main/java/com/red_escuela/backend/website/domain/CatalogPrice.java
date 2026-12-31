package com.red_escuela.backend.website.domain;

import com.red_escuela.backend.shared.domain.Money;

public record CatalogPrice(Money installment, Money enrollmentFee) {
}
