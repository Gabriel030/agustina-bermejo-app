package com.red_escuela.backend.billing.usecase.cohort;

import com.red_escuela.backend.billing.cohort.service.CreateProgramCohortTransaction;
import com.red_escuela.backend.billing.dto.CreateProgramCohortRequest;
import com.red_escuela.backend.billing.dto.ProgramCohortResponse;
import com.red_escuela.backend.billing.cohort.service.ProgramCohortCreatorNameResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateProgramCohortService implements CreateProgramCohortUseCase {

    private final CreateProgramCohortTransaction createTransaction;
    private final ProgramCohortCreatorNameResolver creatorNameResolver;

    public CreateProgramCohortService(CreateProgramCohortTransaction createTransaction, ProgramCohortCreatorNameResolver creatorNameResolver) {
        this.createTransaction = createTransaction;
        this.creatorNameResolver = creatorNameResolver;
    }

    @Override
    public ProgramCohortResponse.CohortWithCreator create(Long templateId, CreateProgramCohortRequest request) {
        return creatorNameResolver.attachCreatorName(createTransaction.create(templateId, request));
    }
}
