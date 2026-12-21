package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.UiStateResponse;
import com.red_escuela.backend.identity.dto.UpdateUiStateRequest;
import com.red_escuela.backend.identity.usecase.uistate.GetUiStateUseCase;
import com.red_escuela.backend.identity.usecase.uistate.PutUiStateUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UiStateController {

    private final GetUiStateUseCase getUiStateUseCase;
    private final PutUiStateUseCase putUiStateUseCase;

    public UiStateController(GetUiStateUseCase getUiStateUseCase, PutUiStateUseCase putUiStateUseCase) {
        this.getUiStateUseCase = getUiStateUseCase;
        this.putUiStateUseCase = putUiStateUseCase;
    }

    @GetMapping("/me/ui-state/{key}")
    public UiStateResponse getUiState(@PathVariable String key) {
        return getUiStateUseCase.getUiState(key);
    }

    @PutMapping("/me/ui-state/{key}")
    public UiStateResponse putUiState(@PathVariable String key, @Valid @RequestBody UpdateUiStateRequest request) {
        return putUiStateUseCase.putUiState(key, request.value());
    }
}
