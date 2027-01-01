package com.red_escuela.backend.billing.pricing.domain;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import java.time.LocalDate;

public record CourseEditionPriceQuote(Long editionId, String courseName, LocalDate startDate, Long priceId, NonNegativeMoney currentAmount,
                                      NonNegativeMoney newAmount, CourseEditionPriceBlock blockedBy) {
}
