package com.red_escuela.backend.shared.pricing;

import java.util.Optional;

public interface OfferingPriceApprovalReader {
    boolean requiresApproval();

    Optional<UnsettledOfferingPrice> findUnsettledPrice(OfferingReference offering, OfferingFee fee);
}
