package com.red_escuela.backend.evaluation.policy;

import java.time.LocalDate;

public final class ApprovalPendingExpiryPolicy {

    public LocalDate gradedBeforeWhichPromotionExpires(LocalDate today, int validityYears) {
        return today.minusYears(validityYears);
    }
}
