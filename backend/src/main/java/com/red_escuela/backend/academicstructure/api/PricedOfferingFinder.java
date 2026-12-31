package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceResolver;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PricedOfferingFinder {

    private final OfferingPriceResolver priceResolver;
    private final CurrentBillingModePort billingMode;

    public PricedOfferingFinder(OfferingPriceResolver priceResolver, CurrentBillingModePort billingMode) {
        this.priceResolver = priceResolver;
        this.billingMode = billingMode;
    }

    public Set<Long> findPricedProgramIds(Collection<Long> programIds) {
        if (!requiresPrice()) {
            return Set.copyOf(programIds);
        }
        Set<Long> priced = idsWithPositivePrice(programIds, true, OfferingFee.MONTHLY_INSTALLMENT);
        priced.retainAll(idsWithPositivePrice(programIds, true, OfferingFee.ENROLLMENT_FEE));
        return priced;
    }

    public Set<Long> findPricedCourseIds(Collection<Long> courseIds) {
        return requiresPrice() ? idsWithPositivePrice(courseIds, false, OfferingFee.MONTHLY_INSTALLMENT) : Set.copyOf(courseIds);
    }

    public boolean isProgramPriced(Long programId) {
        return findPricedProgramIds(List.of(programId)).contains(programId);
    }

    public boolean isCoursePriced(Long courseId) {
        return findPricedCourseIds(List.of(courseId)).contains(courseId);
    }

    private Set<Long> idsWithPositivePrice(Collection<Long> offeringIds, boolean programs, OfferingFee fee) {
        return priceResolver.findCurrentListPrices(offeringIds, programs, fee).entrySet().stream()
                .filter(price -> price.getValue().amount().signum() > 0)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private boolean requiresPrice() {
        return billingMode.currentMode() == BillingMode.FULL;
    }
}
