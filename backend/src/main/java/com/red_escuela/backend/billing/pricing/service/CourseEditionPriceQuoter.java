package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionPricingView;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceAdjustment;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceBlock;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceQuote;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import com.red_escuela.backend.billing.pricing.repository.PriceRepository;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CourseEditionPriceQuoter {

    private final CourseCatalogFinder courseCatalogFinder;
    private final PriceRepository priceRepository;
    private final Clock clock;

    public CourseEditionPriceQuoter(CourseCatalogFinder courseCatalogFinder, PriceRepository priceRepository, Clock clock) {
        this.courseCatalogFinder = courseCatalogFinder;
        this.priceRepository = priceRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CourseEditionPriceQuote> quoteCourseEditionPrices(Long courseId, CourseEditionPriceAdjustment adjustment) {
        LocalDate today = LocalDate.now(clock);
        Optional<Price> coursePrice = priceRepository.findByCourseIdAndFeeTypeAndAcademicOfferingCycleIdIsNull(courseId, FeeType.MONTHLY_INSTALLMENT);
        return courseCatalogFinder.findEditionsForPricing(courseId).stream()
                .map(edition -> quoteEdition(edition, coursePrice, adjustment, today))
                .toList();
    }

    private CourseEditionPriceQuote quoteEdition(CourseEditionPricingView edition, Optional<Price> coursePrice, CourseEditionPriceAdjustment adjustment,
                                                 LocalDate today) {
        Optional<Price> ownPrice = priceRepository.findByAcademicOfferingCycleIdAndFeeType(edition.editionId(), FeeType.MONTHLY_INSTALLMENT);
        NonNegativeMoney current = ownPrice.flatMap(price -> price.findVersionEffectiveOn(today))
                .or(() -> coursePrice.flatMap(price -> price.findVersionEffectiveOn(today)))
                .map(PriceVersion::finalAmount)
                .orElse(null);
        NonNegativeMoney proposed = adjustment == null ? null : adjustment.newAmountFor(current);
        CourseEditionPriceBlock block = null;
        if (edition.hasStartedBy(today)) {
            block = CourseEditionPriceBlock.STARTED;
        } else if (ownPrice.flatMap(Price::findOpenProposal).isPresent()) {
            block = CourseEditionPriceBlock.PENDING_APPROVAL;
        } else if (adjustment != null && proposed == null) {
            block = CourseEditionPriceBlock.NO_CURRENT_PRICE;
        }
        return new CourseEditionPriceQuote(edition.editionId(), edition.courseName(), edition.startDate(), ownPrice.map(Price::getId).orElse(null),
                current, proposed, block);
    }
}
