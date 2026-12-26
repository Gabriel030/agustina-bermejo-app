package com.red_escuela.backend.billing.exemption.service;

import com.red_escuela.backend.billing.discount.service.DiscountActorResolver;
import com.red_escuela.backend.billing.exemption.operation.GrantEnrollmentFeeExemptionCommand;
import com.red_escuela.backend.billing.exemption.operation.GrantEnrollmentFeeExemptionOperation;
import com.red_escuela.backend.billing.exemption.operation.RevokeEnrollmentFeeExemptionCommand;
import com.red_escuela.backend.billing.exemption.operation.RevokeEnrollmentFeeExemptionOperation;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionAuthorizationPort;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionRequestOutcome;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentFeeExemptionAuthorizationPortAdapter implements EnrollmentFeeExemptionAuthorizationPort {
    private final BillingOperationPipeline pipeline;
    private final GrantEnrollmentFeeExemptionOperation grantOperation;
    private final RevokeEnrollmentFeeExemptionOperation revokeOperation;
    private final DiscountActorResolver actorResolver;

    public EnrollmentFeeExemptionAuthorizationPortAdapter(BillingOperationPipeline pipeline, GrantEnrollmentFeeExemptionOperation grantOperation,
                                                          RevokeEnrollmentFeeExemptionOperation revokeOperation, DiscountActorResolver actorResolver) {
        this.pipeline = pipeline;
        this.grantOperation = grantOperation;
        this.revokeOperation = revokeOperation;
        this.actorResolver = actorResolver;
    }

    @Override
    public EnrollmentFeeExemptionRequestOutcome requestGrant(Long programEnrollmentId, Long templateId, int slot, String reason) {
        return outcomeOf(pipeline.runOperation(grantOperation, GrantEnrollmentFeeExemptionCommand.byPerson(programEnrollmentId, templateId, slot, reason,
                actorResolver.currentPersonId(), actorResolver.currentActorAppliesAdjustmentsWithoutApproval())));
    }

    @Override
    public EnrollmentFeeExemptionRequestOutcome requestRevocation(Long exemptionId, String notes) {
        return outcomeOf(pipeline.runOperation(revokeOperation, RevokeEnrollmentFeeExemptionCommand.byPerson(exemptionId, notes,
                actorResolver.currentPersonId(), actorResolver.currentActorAppliesAdjustmentsWithoutApproval())));
    }

    private EnrollmentFeeExemptionRequestOutcome outcomeOf(BillingOperationOutcome<Long> outcome) {
        return switch (outcome) {
            case BillingOperationOutcome.Processed<Long> processed -> EnrollmentFeeExemptionRequestOutcome.processed(processed.result());
            case BillingOperationOutcome.AwaitingAuthorization<Long> awaiting -> EnrollmentFeeExemptionRequestOutcome.awaitingAuthorization(awaiting.authorizationRequestId());
        };
    }
}
