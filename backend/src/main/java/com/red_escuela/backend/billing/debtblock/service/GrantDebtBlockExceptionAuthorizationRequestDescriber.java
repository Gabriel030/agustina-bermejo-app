package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescriber;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DescriptionLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DetailBlock;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectTone;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GrantDebtBlockExceptionAuthorizationRequestDescriber implements AuthorizationRequestDescriber<GrantDebtBlockExceptionCommand> {

    @Override
    public BillingOperationType type() {
        return BillingOperationType.GRANT_DEBT_BLOCK_EXCEPTION;
    }

    @Override
    public AuthorizationRequestDescription describe(GrantDebtBlockExceptionCommand command, Long authorizationRequestId) {
        String target = command.context() == DebtBlockContext.SUBJECT_ENROLLMENT ? "anotarse a materias" : "anotarse a mesas finales";
        List<DescriptionLine> lines = List.of(new DescriptionLine("Alumno", "N.º " + command.studentId()), new DescriptionLine("Habilita para", target),
                new DescriptionLine("Período", "N.º " + command.termId()), new DescriptionLine("Motivo", command.reason()));
        List<EffectLine> effects = List.of(new EffectLine(EffectTone.WARNING,
                "El alumno podrá anotarse aunque tenga deuda vencida, hasta que termine el período; la deuda no cambia."));
        return new AuthorizationRequestDescription("Habilitar al alumno " + command.studentId() + " para " + target + " pese al bloqueo por deuda", null, null, lines,
                effects, DetailBlock.none());
    }
}
