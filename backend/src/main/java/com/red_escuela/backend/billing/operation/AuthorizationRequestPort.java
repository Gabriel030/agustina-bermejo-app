package com.red_escuela.backend.billing.operation;

import java.time.LocalDate;

public interface AuthorizationRequestPort {
    Long openAuthorizationRequest(BillingOperationType type, Object context, AuthorizationPermission requiredPermission, String reason, LocalDate expiresOn);
}
