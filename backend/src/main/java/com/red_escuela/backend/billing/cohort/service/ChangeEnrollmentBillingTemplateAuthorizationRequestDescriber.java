package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.billing.cohort.operation.ChangeEnrollmentBillingTemplateCommand;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescriber;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DescriptionLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DetailBlock;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectTone;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ChangeEnrollmentBillingTemplateAuthorizationRequestDescriber implements AuthorizationRequestDescriber<ChangeEnrollmentBillingTemplateCommand> {
    private final ProgramYearBillingTemplateRepository templateRepository;

    public ChangeEnrollmentBillingTemplateAuthorizationRequestDescriber(ProgramYearBillingTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.CHANGE_ENROLLMENT_BILLING_TEMPLATE;
    }

    @Override
    public AuthorizationRequestDescription describe(ChangeEnrollmentBillingTemplateCommand command, Long authorizationRequestId) {
        List<DescriptionLine> lines = new ArrayList<>();
        lines.add(new DescriptionLine("Inscripción", "N.º " + command.programEnrollmentId()));
        templateRepository.findById(command.newTemplateId())
                .ifPresent(template -> lines.add(new DescriptionLine("Año de cobro nuevo", String.valueOf(template.termYear()))));
        List<EffectLine> effects = List.of(new EffectLine(EffectTone.WARNING, "Las cuotas siguientes del alumno se arman con los precios de la plantilla nueva."));
        return new AuthorizationRequestDescription("Pasar la inscripción " + command.programEnrollmentId() + " a la plantilla de cobro " + command.newTemplateId(),
                null, null, lines, effects, DetailBlock.none());
    }
}
