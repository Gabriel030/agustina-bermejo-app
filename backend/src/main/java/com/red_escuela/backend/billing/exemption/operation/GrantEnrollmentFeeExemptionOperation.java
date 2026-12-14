package com.red_escuela.backend.billing.exemption.operation;

import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeExemptionRegistrar;
import com.red_escuela.backend.shared.event.DomainEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GrantEnrollmentFeeExemptionOperation implements BillingOperation<GrantEnrollmentFeeExemptionCommand, Long> {
    private final EnrollmentFeeExemptionRegistrar registrar;

    public GrantEnrollmentFeeExemptionOperation(EnrollmentFeeExemptionRegistrar registrar) {
        this.registrar = registrar;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.GRANT_ENROLLMENT_FEE_EXEMPTION;
    }

    @Override
    public Class<GrantEnrollmentFeeExemptionCommand> contextType() {
        return GrantEnrollmentFeeExemptionCommand.class;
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
    public void requireValidContext(GrantEnrollmentFeeExemptionCommand command) {
        registrar.requireGrantable(command.programEnrollmentId(), command.templateId(), command.slot());
    }

    @Override
    public Long processOperation(GrantEnrollmentFeeExemptionCommand command) {
        return registrar.registerGrant(command.programEnrollmentId(), command.templateId(), command.slot(), command.reason(), command.requestedByPersonId(),
                command.authorizationRequestId());
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(GrantEnrollmentFeeExemptionCommand command, Long exemptionId) {
        return List.of();
    }
}
