package com.red_escuela.backend.billing.pricing.dto;

import org.springframework.lang.Nullable;
import java.util.List;

public record CourseEditionPriceChangeResponse(List<PriceVersionResponse> versions, @Nullable Long authorizationRequestId) {
}
