package com.red_escuela.backend.shared.pricing;

import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;

public record UnsettledOfferingPrice(UnsettledPriceStatus status, Money amount, LocalDate effectiveFrom, String rejectionReason) {
}
