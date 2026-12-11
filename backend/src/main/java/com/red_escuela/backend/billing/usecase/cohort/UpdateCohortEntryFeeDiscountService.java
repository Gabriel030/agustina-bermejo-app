package com.red_escuela.backend.billing.usecase.cohort;

import com.red_escuela.backend.billing.cohort.service.UpdateCohortEntryFeeDiscountTransaction;
import com.red_escuela.backend.billing.dto.ProgramCohortResponse;
import com.red_escuela.backend.billing.cohort.service.ProgramCohortCreatorNameResolver;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Percentage;

@UseCase
public class UpdateCohortEntryFeeDiscountService implements UpdateCohortEntryFeeDiscountUseCase {

    private final UpdateCohortEntryFeeDiscountTransaction updateTransaction;
    private final ProgramCohortCreatorNameResolver creatorNameResolver;

    public UpdateCohortEntryFeeDiscountService(UpdateCohortEntryFeeDiscountTransaction updateTransaction, ProgramCohortCreatorNameResolver creatorNameResolver) {
        this.updateTransaction = updateTransaction;
        this.creatorNameResolver = creatorNameResolver;
    }

    @Override
    public ProgramCohortResponse.CohortWithCreator update(Long cohortId, Percentage discount) {
        return creatorNameResolver.attachCreatorName(updateTransaction.update(cohortId, discount));
    }
}
