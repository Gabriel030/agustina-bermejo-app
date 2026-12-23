package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.billing.annualupfront.dto.ReplaceAnnualUpfrontDefinitionRequest;
import com.red_escuela.backend.billing.annualupfront.dto.ReplacedAnnualUpfrontDefinitionResponse;
import com.red_escuela.backend.billing.annualupfront.usecase.ReplaceAnnualUpfrontDefinitionUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class AnnualUpfrontDefinitionReplacementController {
    private final ReplaceAnnualUpfrontDefinitionUseCase replaceUseCase;

    public AnnualUpfrontDefinitionReplacementController(ReplaceAnnualUpfrontDefinitionUseCase replaceUseCase) {
        this.replaceUseCase = replaceUseCase;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/discount-definitions/{id}/annual-upfront-replacement")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "billing.manage_year_billing_template")
    public ReplacedAnnualUpfrontDefinitionResponse replaceDefinition(@PathVariable Long id, @Valid @RequestBody ReplaceAnnualUpfrontDefinitionRequest request) {
        return ReplacedAnnualUpfrontDefinitionResponse.from(replaceUseCase.replaceDefinition(request.toCommand(id)));
    }
}
