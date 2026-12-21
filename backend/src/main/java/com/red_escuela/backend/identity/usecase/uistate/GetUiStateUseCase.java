package com.red_escuela.backend.identity.usecase.uistate;

import com.red_escuela.backend.identity.dto.UiStateResponse;

public interface GetUiStateUseCase {
    UiStateResponse getUiState(String key);
}
