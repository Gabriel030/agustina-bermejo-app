package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.annualupfront.exception.AnnualUpfrontBillingTemplateNotFoundException;
import com.red_escuela.backend.billing.configuration.service.YearCycleFactory;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.planning.domain.YearCycle;
import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class AnnualUpfrontListPriceReader {
    private final ProgramYearBillingTemplateRepository templateRepository;
    private final YearCycleFactory cycleFactory;
    private final PriceReader priceReader;
    private final Clock clock;

    public AnnualUpfrontListPriceReader(ProgramYearBillingTemplateRepository templateRepository, YearCycleFactory cycleFactory, PriceReader priceReader, Clock clock) {
        this.templateRepository = templateRepository;
        this.cycleFactory = cycleFactory;
        this.priceReader = priceReader;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AnnualUpfrontListPrice findListPrice(Long programId, Long termId) {
        ProgramYearBillingTemplate template = templateRepository.findByProgramIdAndTermId(programId, termId)
                .orElseThrow(() -> new AnnualUpfrontBillingTemplateNotFoundException("La carrera no tiene configuración de cobro para ese período"));
        LocalDate today = LocalDate.now(clock);
        YearCycle cycle = cycleFactory.cycleOf(template, today.getYear());
        LocalDate termStart = cycle.termStart().atDay(1);
        LocalDate effectiveOn = today.isAfter(termStart) ? today : termStart;
        Optional<PriceVersionResolution> resolution = priceReader.findPriceVersionEffectiveOn(OfferingReference.ofProgram(programId), FeeType.MONTHLY_INSTALLMENT, effectiveOn);
        return AnnualUpfrontListPrice.of(effectiveOn, cycle.yearTerms().recurringFeeInvoicesCount(), resolution);
    }
}
