package com.red_escuela.backend.billing.authorization.domain;

import java.time.Instant;

public record FoundAuthorizationRequest(Long id, AuthorizationRequestStatus status, Instant requestedAt, Instant decidedAt, String decisionReason) {

    public boolean isPending() {
        return status == AuthorizationRequestStatus.PENDING;
    }

    public boolean isRejected() {
        return status == AuthorizationRequestStatus.REJECTED;
    }
}
