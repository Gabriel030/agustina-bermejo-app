package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.api.CourseEditionRemovalPort;
import com.red_escuela.backend.billing.pricing.exception.CourseEditionWithOwnPriceException;
import com.red_escuela.backend.billing.pricing.repository.PriceRepository;
import org.springframework.stereotype.Component;

@Component
public class BillingCourseEditionRemovalGuard implements CourseEditionRemovalPort {

    private final PriceRepository priceRepository;

    public BillingCourseEditionRemovalGuard(PriceRepository priceRepository) {
        this.priceRepository = priceRepository;
    }

    @Override
    public void requireRemovableCourseEdition(Long editionId) {
        if (priceRepository.existsByAcademicOfferingCycleId(editionId)) {
            throw new CourseEditionWithOwnPriceException();
        }
    }
}
