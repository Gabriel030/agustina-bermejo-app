package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.shared.domain.Money;

public record MyExamFeeResponse(Long registrationId, Money amount) {
}
