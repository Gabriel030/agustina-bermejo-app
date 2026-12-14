package com.red_escuela.backend.billing.exemption.service;

import com.red_escuela.backend.billing.exemption.operation.RevokeEnrollmentFeeExemptionCommand;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescriber;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DescriptionLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DetailBlock;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectTone;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RevokeEnrollmentFeeExemptionAuthorizationRequestDescriber implements AuthorizationRequestDescriber<RevokeEnrollmentFeeExemptionCommand> {

    @Override
    public BillingOperationType type() {
        return BillingOperationType.REVOKE_ENROLLMENT_FEE_EXEMPTION;
    }

    @Override
    public AuthorizationRequestDescription describe(RevokeEnrollmentFeeExemptionCommand command, Long authorizationRequestId) {
        List<DescriptionLine> lines = new ArrayList<>();
        lines.add(new DescriptionLine("Exención", "N.º " + command.exemptionId()));
        if (command.notes() != null && !command.notes().isBlank()) {
            lines.add(new DescriptionLine("Motivo de la revocación", command.notes().strip()));
        }
        List<EffectLine> effects = List.of(new EffectLine(EffectTone.WARNING, "El alumno vuelve a quedar bloqueado para los trámites si la matrícula está impaga."));
        return new AuthorizationRequestDescription("Revocar la exención de matrícula " + command.exemptionId(), null, null, lines, effects, DetailBlock.none());
    }
}
