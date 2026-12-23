package com.red_escuela.backend.billing.annualupfront.usecase;

import com.red_escuela.backend.billing.annualupfront.service.ReplaceAnnualUpfrontDefinitionCommand;
import com.red_escuela.backend.billing.annualupfront.service.ReplacedAnnualUpfrontDefinition;

public interface ReplaceAnnualUpfrontDefinitionUseCase {

    ReplacedAnnualUpfrontDefinition replaceDefinition(ReplaceAnnualUpfrontDefinitionCommand command);
}
