package com.red_escuela.backend.billing.pricing.policy;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;

public record CourseEditionPriceItem(Long editionId, NonNegativeMoney currentAmount, NonNegativeMoney newAmount) {
}
