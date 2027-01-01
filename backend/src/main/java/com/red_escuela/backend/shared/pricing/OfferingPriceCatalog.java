package com.red_escuela.backend.shared.pricing;

import com.red_escuela.backend.shared.domain.Money;
import java.time.LocalDate;

public interface OfferingPriceCatalog {
    void registerInitialOfferingPrice(OfferingReference offering, OfferingFee fee, Money amount, LocalDate requestedStart, Long actorPersonId);

    void registerHistoricalOfferingPrice(OfferingReference offering, OfferingFee fee, Money amount, Long actorPersonId);

    void adjustOfferingPrice(OfferingReference offering, OfferingFee fee, Money amount, LocalDate requestedStart, Long actorPersonId);
}
