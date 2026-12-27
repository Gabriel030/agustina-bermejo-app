package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.billing.annualupfront.dto.AnnualUpfrontListPriceResponse;
import com.red_escuela.backend.billing.annualupfront.usecase.ViewAnnualUpfrontListPriceUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class AnnualUpfrontListPriceController {
    private final ViewAnnualUpfrontListPriceUseCase viewListPriceUseCase;

    public AnnualUpfrontListPriceController(ViewAnnualUpfrontListPriceUseCase viewListPriceUseCase) {
        this.viewListPriceUseCase = viewListPriceUseCase;
    }

    @GetMapping("/billing-configuration/ANNUAL_UPFRONT/programs/{programId}/terms/{termId}/list-price")
    @RequiresPermission(code = "billing.read_year_billing_templates")
    public AnnualUpfrontListPriceResponse viewListPrice(@PathVariable Long programId, @PathVariable Long termId) {
        return AnnualUpfrontListPriceResponse.from(viewListPriceUseCase.viewListPrice(programId, termId));
    }
}
