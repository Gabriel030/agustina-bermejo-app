package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.annualupfront.repository.AnnualUpfrontRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnualUpfrontCurrentTermsReader {
    private final AnnualUpfrontTermsReader termsReader;
    private final AnnualUpfrontRequestRepository requestRepository;

    public AnnualUpfrontCurrentTermsReader(AnnualUpfrontTermsReader termsReader, AnnualUpfrontRequestRepository requestRepository) {
        this.termsReader = termsReader;
        this.requestRepository = requestRepository;
    }

    @Transactional(readOnly = true)
    public AnnualUpfrontCurrentTerms findCurrentTerms() {
        AnnualUpfrontTermsView terms = termsReader.findCurrentTermsWithPublisher();
        long acceptedCount = requestRepository.countDistinctRequestersOfTermsVersion(terms.version());
        return new AnnualUpfrontCurrentTerms(terms, acceptedCount);
    }
}
