package com.red_escuela.backend.identity.usecase.uistate;

import com.red_escuela.backend.identity.dto.UiStateResponse;
import com.red_escuela.backend.shared.UseCase;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@UseCase
public class PutUiStateService implements PutUiStateUseCase {

    private final Clock clock;

    public PutUiStateService(Clock clock) {
        this.clock = clock;
    }

    @Override
    public UiStateResponse putUiState(String key, Map<String, Object> value) {
        return new UiStateResponse(key, value, Instant.now(clock));
    }
}
