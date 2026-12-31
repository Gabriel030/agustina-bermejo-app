package com.red_escuela.backend.billing.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record RefundRequestResponse(@Schema(nullable = true) Long authorizationRequestId, List<RefundResponse> parts) {
}
