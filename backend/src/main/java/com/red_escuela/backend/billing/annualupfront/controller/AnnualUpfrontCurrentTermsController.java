package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.billing.annualupfront.dto.AnnualUpfrontCurrentTermsResponse;
import com.red_escuela.backend.billing.annualupfront.usecase.ViewAnnualUpfrontCurrentTermsUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class AnnualUpfrontCurrentTermsController {
    private final ViewAnnualUpfrontCurrentTermsUseCase viewCurrentTermsUseCase;

    public AnnualUpfrontCurrentTermsController(ViewAnnualUpfrontCurrentTermsUseCase viewCurrentTermsUseCase) {
        this.viewCurrentTermsUseCase = viewCurrentTermsUseCase;
    }

    @GetMapping("/billing-configuration/ANNUAL_UPFRONT/current-terms")
    @RequiresPermission(code = "billing.read_year_billing_templates")
    public AnnualUpfrontCurrentTermsResponse viewCurrentTerms() {
        return AnnualUpfrontCurrentTermsResponse.from(viewCurrentTermsUseCase.viewCurrentTerms());
    }
}
