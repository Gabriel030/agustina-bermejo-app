package com.red_escuela.backend.billing.exemption.service;

import com.red_escuela.backend.billing.exemption.operation.GrantEnrollmentFeeExemptionCommand;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescriber;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DescriptionLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DetailBlock;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectTone;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GrantEnrollmentFeeExemptionAuthorizationRequestDescriber implements AuthorizationRequestDescriber<GrantEnrollmentFeeExemptionCommand> {

    @Override
    public BillingOperationType type() {
        return BillingOperationType.GRANT_ENROLLMENT_FEE_EXEMPTION;
    }

    @Override
    public AuthorizationRequestDescription describe(GrantEnrollmentFeeExemptionCommand command, Long authorizationRequestId) {
        List<DescriptionLine> lines = List.of(new DescriptionLine("Inscripción", "N.º " + command.programEnrollmentId()),
                new DescriptionLine("Matrícula", "Cuota " + command.slot()), new DescriptionLine("Motivo", command.reason().strip()));
        List<EffectLine> effects = List.of(new EffectLine(EffectTone.WARNING, "El alumno podrá hacer trámites sin pagar la matrícula; la deuda sigue en su cuenta."));
        return new AuthorizationRequestDescription("Exención de la matrícula " + command.slot(), null, null, lines, effects, DetailBlock.none());
    }
}
