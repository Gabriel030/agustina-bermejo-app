package com.red_escuela.backend.billing.cohort.operation;

import com.red_escuela.backend.billing.authorization.service.DirectorAuthorizationHandler;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.operation.OperationPreHandlers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class EnrollmentBillingTemplateOperationHandlersConfiguration {

    @Bean
    public OperationPreHandlers changeEnrollmentBillingTemplatePreHandlers(DirectorAuthorizationHandler directorAuthorizationHandler) {
        return new OperationPreHandlers(BillingOperationType.CHANGE_ENROLLMENT_BILLING_TEMPLATE, List.of(directorAuthorizationHandler));
    }
}
