package com.red_escuela.backend.billing.exemption.operation;

import com.red_escuela.backend.billing.authorization.service.DirectorAuthorizationHandler;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.operation.OperationPreHandlers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class EnrollmentFeeExemptionOperationHandlersConfiguration {

    @Bean
    public OperationPreHandlers grantEnrollmentFeeExemptionPreHandlers(DirectorAuthorizationHandler directorAuthorizationHandler) {
        return new OperationPreHandlers(BillingOperationType.GRANT_ENROLLMENT_FEE_EXEMPTION, List.of(directorAuthorizationHandler));
    }

    @Bean
    public OperationPreHandlers revokeEnrollmentFeeExemptionPreHandlers(DirectorAuthorizationHandler directorAuthorizationHandler) {
        return new OperationPreHandlers(BillingOperationType.REVOKE_ENROLLMENT_FEE_EXEMPTION, List.of(directorAuthorizationHandler));
    }
}
