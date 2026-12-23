package com.red_escuela.backend.billing.annualupfront.usecase;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontCurrentTerms;
import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontCurrentTermsReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ViewAnnualUpfrontCurrentTermsService implements ViewAnnualUpfrontCurrentTermsUseCase {
    private final AnnualUpfrontCurrentTermsReader reader;

    public ViewAnnualUpfrontCurrentTermsService(AnnualUpfrontCurrentTermsReader reader) {
        this.reader = reader;
    }

    @Override
    public AnnualUpfrontCurrentTerms viewCurrentTerms() {
        return reader.findCurrentTerms();
    }
}
