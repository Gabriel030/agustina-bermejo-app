package com.red_escuela.backend.onboarding.usecase.setupstatus;

import com.red_escuela.backend.onboarding.dto.SetupStatusResponse;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import java.util.List;

@UseCase
public class GetSetupStatusService implements GetSetupStatusUseCase {

    @Override
    public SetupStatusResponse getSetupStatus() {
        return new SetupStatusResponse(List.of(), BillingMode.OFF);
    }
}
