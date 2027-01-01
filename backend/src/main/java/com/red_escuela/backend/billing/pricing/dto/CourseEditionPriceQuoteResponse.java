package com.red_escuela.backend.billing.pricing.dto;

import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceBlock;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceQuote;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import java.time.LocalDate;
import org.springframework.lang.Nullable;

public record CourseEditionPriceQuoteResponse(Long editionId, @Nullable LocalDate startDate, @Nullable Long priceId,
                                              @Nullable NonNegativeMoney currentAmount, @Nullable NonNegativeMoney newAmount,
                                              @Nullable Money difference, @Nullable CourseEditionPriceBlock blockedBy) {

    public static CourseEditionPriceQuoteResponse from(CourseEditionPriceQuote quote) {
        Money difference = quote.currentAmount() == null || quote.newAmount() == null ? null
                : quote.newAmount().value().minus(quote.currentAmount().value());
        return new CourseEditionPriceQuoteResponse(quote.editionId(), quote.startDate(), quote.priceId(), quote.currentAmount(), quote.newAmount(),
                difference, quote.blockedBy());
    }
}
