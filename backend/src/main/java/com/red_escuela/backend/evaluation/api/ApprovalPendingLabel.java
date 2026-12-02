package com.red_escuela.backend.evaluation.api;

import java.util.List;

public final class ApprovalPendingLabel {

    private static final String PREFIX = "Promocionada, falta: ";

    private ApprovalPendingLabel() {
    }

    public static String of(List<String> pendingRequirements) {
        return PREFIX + String.join(", ", pendingRequirements);
    }
}
