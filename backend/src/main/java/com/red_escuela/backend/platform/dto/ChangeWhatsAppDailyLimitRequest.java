package com.red_escuela.backend.platform.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.red_escuela.backend.platform.specialist.FeatureChangeReasonValidator;

public record ChangeWhatsAppDailyLimitRequest(
        @NotNull @Min(1) @Max(1000) Integer dailyLimit,
        @NotBlank @Size(min = FeatureChangeReasonValidator.MIN_LENGTH, max = FeatureChangeReasonValidator.MAX_LENGTH) String reason) {
}
