package com.red_escuela.backend.billing.annualupfront.usecase;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontDefinitionReplacer;
import com.red_escuela.backend.billing.annualupfront.service.ReplaceAnnualUpfrontDefinitionCommand;
import com.red_escuela.backend.billing.annualupfront.service.ReplacedAnnualUpfrontDefinition;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReplaceAnnualUpfrontDefinitionService implements ReplaceAnnualUpfrontDefinitionUseCase {
    private final AnnualUpfrontDefinitionReplacer replacer;

    public ReplaceAnnualUpfrontDefinitionService(AnnualUpfrontDefinitionReplacer replacer) {
        this.replacer = replacer;
    }

    @Override
    public ReplacedAnnualUpfrontDefinition replaceDefinition(ReplaceAnnualUpfrontDefinitionCommand command) {
        return replacer.replace(command);
    }
}
