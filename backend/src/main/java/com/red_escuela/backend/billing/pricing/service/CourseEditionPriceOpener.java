package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.api.OfferingCurrencyFinder;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.billing.pricing.repository.PriceRepository;
import org.springframework.stereotype.Component;

@Component
public class CourseEditionPriceOpener {

    private final PriceRepository priceRepository;
    private final PriceLocker priceLocker;
    private final OfferingCurrencyFinder currencyFinder;

    public CourseEditionPriceOpener(PriceRepository priceRepository, PriceLocker priceLocker, OfferingCurrencyFinder currencyFinder) {
        this.priceRepository = priceRepository;
        this.priceLocker = priceLocker;
        this.currencyFinder = currencyFinder;
    }

    public Price lockOrOpenEditionPrice(Long courseId, Long editionId, String courseName) {
        return priceRepository.findByAcademicOfferingCycleIdAndFeeType(editionId, FeeType.MONTHLY_INSTALLMENT)
                .map(price -> priceLocker.lockForUpdate(price.getId()))
                .orElseGet(() -> priceRepository.saveAndFlush(Price.forCourseEdition(courseId, editionId, FeeType.MONTHLY_INSTALLMENT,
                        currencyFinder.requireCourseCurrency(courseId), "Cuota mensual de " + courseName + " (comisión " + editionId + ")")));
    }
}
