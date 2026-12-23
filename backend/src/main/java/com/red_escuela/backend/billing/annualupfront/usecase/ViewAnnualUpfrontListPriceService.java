package com.red_escuela.backend.billing.annualupfront.usecase;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontListPrice;
import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontListPriceReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ViewAnnualUpfrontListPriceService implements ViewAnnualUpfrontListPriceUseCase {
    private final AnnualUpfrontListPriceReader reader;

    public ViewAnnualUpfrontListPriceService(AnnualUpfrontListPriceReader reader) {
        this.reader = reader;
    }

    @Override
    public AnnualUpfrontListPrice viewListPrice(Long programId, Long termId) {
        return reader.findListPrice(programId, termId);
    }
}
