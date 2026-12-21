package com.red_escuela.backend.identity.usecase.uistate;

import com.red_escuela.backend.identity.dto.UiStateResponse;
import com.red_escuela.backend.identity.domain.UiStateNotFoundException;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetUiStateService implements GetUiStateUseCase {

    @Override
    public UiStateResponse getUiState(String key) {
        throw new UiStateNotFoundException(key);
    }
}
