package com.red_escuela.backend.billing.authorization.service;

import com.red_escuela.backend.billing.operation.AuthorizationPermission;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.operation.DirectorApprovable;
import com.red_escuela.backend.billing.operation.PreProcessingHandler;
import com.red_escuela.backend.billing.operation.PreProcessingResult;
import com.red_escuela.backend.billing.operation.PriorAuthorization;
import org.springframework.stereotype.Component;

@Component
public class DirectorAuthorizationHandler implements PreProcessingHandler<DirectorApprovable> {

    @Override
    public PreProcessingResult handleBeforeProcessing(BillingOperationType type, DirectorApprovable context, PriorAuthorization priorAuthorization) {
        if (priorAuthorization == PriorAuthorization.APPROVED || context.requestedByDirector()) {
            return PreProcessingResult.proceed();
        }
        if (context.authorizationExpiresOn() == null) {
            return PreProcessingResult.requireAuthorization(AuthorizationPermission.DECIDE_AUTHORIZATION_REQUEST, context.authorizationReason());
        }
        return PreProcessingResult.requireAuthorizationUntil(AuthorizationPermission.DECIDE_AUTHORIZATION_REQUEST, context.authorizationReason(), context.authorizationExpiresOn());
    }
}
