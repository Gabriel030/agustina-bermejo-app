package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.enrollment.api.CourseAgreedPricePort;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Component
public class BillingCourseAgreedPriceAdapter implements CourseAgreedPricePort {
    private final PriceReader priceReader;
    private final Clock clock;

    public BillingCourseAgreedPriceAdapter(PriceReader priceReader, Clock clock) {
        this.priceReader = priceReader;
        this.clock = clock;
    }

    @Override
    public Optional<Long> findCoursePriceVersionIdChargedNow(Long courseId, Long academicOfferingCycleId, LocalDate courseStartDate) {
        return priceReader.findCoursePriceVersionFrozenAtStart(courseId, academicOfferingCycleId, FeeType.MONTHLY_INSTALLMENT,
                        courseStartDate, LocalDate.now(clock))
                .map(PriceVersionResolution::priceVersionId);
    }
}
