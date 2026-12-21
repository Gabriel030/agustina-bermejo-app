package com.red_escuela.backend.onboarding.usecase.setupstatus;

import com.red_escuela.backend.onboarding.dto.SetupStatusResponse;
import com.red_escuela.backend.onboarding.specialist.SetupStatusAssembler;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetSetupStatusService implements GetSetupStatusUseCase {

    private final SetupStatusAssembler assembler;

    public GetSetupStatusService(SetupStatusAssembler assembler) {
        this.assembler = assembler;
    }

    @Override
    public SetupStatusResponse getSetupStatus() {
        return assembler.assembleForCurrentCaller();
    }
}
