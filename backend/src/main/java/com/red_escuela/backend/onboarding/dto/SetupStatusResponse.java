package com.red_escuela.backend.onboarding.dto;

import com.red_escuela.backend.shared.module.BillingMode;
import java.util.List;

public record SetupStatusResponse(List<SetupStepResponse> steps, BillingMode billingMode) {
}
