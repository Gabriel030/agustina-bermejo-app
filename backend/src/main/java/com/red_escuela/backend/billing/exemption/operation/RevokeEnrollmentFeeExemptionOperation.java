package com.red_escuela.backend.billing.exemption.operation;

import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionRegistrar;
import com.red_escuela.backend.shared.event.DomainEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RevokeEnrollmentFeeExemptionOperation implements BillingOperation<RevokeEnrollmentFeeExemptionCommand, Long> {
    private final EnrollmentFeeExemptionRegistrar registrar;

    public RevokeEnrollmentFeeExemptionOperation(EnrollmentFeeExemptionRegistrar registrar) {
        this.registrar = registrar;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.REVOKE_ENROLLMENT_FEE_EXEMPTION;
    }

    @Override
    public Class<RevokeEnrollmentFeeExemptionCommand> contextType() {
        return RevokeEnrollmentFeeExemptionCommand.class;
    }

    @Override
    public List<String> validationMoments() {
        return List.of();
    }

    @Override
    public List<Class<? extends DomainEvent>> publishedEventTypes() {
        return List.of();
    }

    @Override
    public void requireValidContext(RevokeEnrollmentFeeExemptionCommand command) {
        registrar.requireRevocable(command.exemptionId());
    }

    @Override
    public Long processOperation(RevokeEnrollmentFeeExemptionCommand command) {
        registrar.registerRevocation(command.exemptionId(), command.notes(), command.requestedByPersonId(), command.authorizationRequestId());
        return command.exemptionId();
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(RevokeEnrollmentFeeExemptionCommand command, Long exemptionId) {
        return List.of();
    }
}
