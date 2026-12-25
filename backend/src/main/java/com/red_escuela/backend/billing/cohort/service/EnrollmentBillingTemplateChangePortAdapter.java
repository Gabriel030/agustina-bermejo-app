package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.billing.cohort.operation.ChangeEnrollmentBillingTemplateCommand;
import com.red_escuela.backend.billing.cohort.operation.ChangeEnrollmentBillingTemplateOperation;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.operation.AuthorizationPendingException;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.enrollment.api.EnrollmentBillingTemplateChangePort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EnrollmentBillingTemplateChangePortAdapter implements EnrollmentBillingTemplateChangePort {

    private final BillingOperationPipeline pipeline;
    private final ChangeEnrollmentBillingTemplateOperation operation;
    private final BillingActorResolver actorResolver;

    public EnrollmentBillingTemplateChangePortAdapter(BillingOperationPipeline pipeline, ChangeEnrollmentBillingTemplateOperation operation,
                                                      BillingActorResolver actorResolver) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.actorResolver = actorResolver;
    }

    @Override
    @Transactional(noRollbackFor = AuthorizationPendingException.class)
    public void changeBillingTemplate(Long programEnrollmentId, Long newTemplateId) {
        pipeline.runOperation(operation, new ChangeEnrollmentBillingTemplateCommand(programEnrollmentId, newTemplateId, actorResolver.currentPersonId(),
                actorResolver.currentActorAppliesPricingAndConfigurationWithoutApproval())).resultOrThrowIfAwaitingAuthorization(AuthorizationPendingException::new);
    }
}
