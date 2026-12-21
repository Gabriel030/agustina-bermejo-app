package com.red_escuela.backend.identity.usecase.uistate;

import com.red_escuela.backend.identity.dto.UiStateResponse;
import com.red_escuela.backend.identity.service.OwnUiStateStore;
import com.red_escuela.backend.shared.UseCase;
import java.util.Map;

@UseCase
public class PutUiStateService implements PutUiStateUseCase {

    private final OwnUiStateStore ownUiStateStore;

    public PutUiStateService(OwnUiStateStore ownUiStateStore) {
        this.ownUiStateStore = ownUiStateStore;
    }

    @Override
    public UiStateResponse putUiState(String key, Map<String, Object> value) {
        return ownUiStateStore.saveState(key, value);
    }
}
