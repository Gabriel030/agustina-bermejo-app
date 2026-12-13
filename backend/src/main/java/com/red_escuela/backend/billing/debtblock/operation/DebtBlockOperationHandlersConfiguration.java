package com.red_escuela.backend.billing.debtblock.operation;

import com.red_escuela.backend.billing.authorization.service.DirectorAuthorizationHandler;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.operation.OperationPreHandlers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DebtBlockOperationHandlersConfiguration {

    @Bean
    public OperationPreHandlers grantDebtBlockExceptionPreHandlers(DirectorAuthorizationHandler directorAuthorizationHandler) {
        return new OperationPreHandlers(BillingOperationType.GRANT_DEBT_BLOCK_EXCEPTION, List.of(directorAuthorizationHandler));
    }
}
