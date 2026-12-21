package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferEstimateResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class EstimateDiscountOfferService implements EstimateDiscountOfferUseCase {

    private final DiscountOfferReader reader;

    public EstimateDiscountOfferService(DiscountOfferReader reader) {
        this.reader = reader;
    }

    @Override
    public DiscountOfferEstimateResponse estimateDiscountOffer(EstimateDiscountOfferCommand command) {
        return reader.estimate(command.category(), command.discountDefinitionId(), command.programId(), command.courseId(), command.terms(), command.coveredInstallments());
    }
}
