package com.red_escuela.backend.billing.annualupfront.usecase;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontListPrice;

public interface ViewAnnualUpfrontListPriceUseCase {

    AnnualUpfrontListPrice viewListPrice(Long programId, Long termId);
}
