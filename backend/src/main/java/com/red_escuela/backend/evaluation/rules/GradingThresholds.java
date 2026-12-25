package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

public record GradingThresholds(Grade minRegular, Grade minApproval, Grade promotion) {
}
