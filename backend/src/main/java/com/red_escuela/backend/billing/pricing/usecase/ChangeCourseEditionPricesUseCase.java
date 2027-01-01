package com.red_escuela.backend.billing.pricing.usecase;

import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceAdjustment;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceQuote;
import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import java.util.List;

public interface ChangeCourseEditionPricesUseCase {

    List<CourseEditionPriceQuote> previewCourseEditionPrices(Long courseId, CourseEditionPriceAdjustment adjustment);

    BillingOperationOutcome<List<PriceVersion>> changeCourseEditionPrices(Long courseId, List<Long> editionIds, CourseEditionPriceAdjustment adjustment,
                                                                          String changeReason);
}
