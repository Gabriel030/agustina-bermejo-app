package com.red_escuela.backend.identity.usecase.uistate;

import com.red_escuela.backend.identity.dto.UiStateResponse;
import com.red_escuela.backend.identity.service.OwnUiStateStore;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetUiStateService implements GetUiStateUseCase {

    private final OwnUiStateStore ownUiStateStore;

    public GetUiStateService(OwnUiStateStore ownUiStateStore) {
        this.ownUiStateStore = ownUiStateStore;
    }

    @Override
    public UiStateResponse getUiState(String key) {
        return ownUiStateStore.readState(key);
    }
}
