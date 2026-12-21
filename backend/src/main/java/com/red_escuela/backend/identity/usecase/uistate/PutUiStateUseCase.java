package com.red_escuela.backend.identity.usecase.uistate;

import com.red_escuela.backend.identity.dto.UiStateResponse;
import java.util.Map;

public interface PutUiStateUseCase {
    UiStateResponse putUiState(String key, Map<String, Object> value);
}
