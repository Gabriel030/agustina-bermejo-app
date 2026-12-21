package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.domain.InvalidUiStateKeyException;
import com.red_escuela.backend.identity.domain.UiStateNotFoundException;
import com.red_escuela.backend.identity.domain.UiStateValueTooLargeException;
import com.red_escuela.backend.identity.dto.UiStateResponse;
import com.red_escuela.backend.identity.entity.UserUiState;
import com.red_escuela.backend.identity.entity.UserUiStateId;
import com.red_escuela.backend.identity.repository.UserUiStateRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class OwnUiStateStore {

    static final int MAX_VALUE_BYTES = 4096;

    private static final Pattern ALLOWED_KEY = Pattern.compile("[a-z0-9.-]{1,64}");

    private final UserUiStateRepository userUiStateRepository;
    private final CurrentPersonService currentPersonService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public OwnUiStateStore(UserUiStateRepository userUiStateRepository, CurrentPersonService currentPersonService,
                           ObjectMapper objectMapper, Clock clock) {
        this.userUiStateRepository = userUiStateRepository;
        this.currentPersonService = currentPersonService;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UiStateResponse readState(String key) {
        requireValidKey(key);
        Long personId = currentPersonService.resolveCurrentPerson().getId();
        UserUiState state = userUiStateRepository.findById(new UserUiStateId(personId, key))
                .orElseThrow(() -> new UiStateNotFoundException(key));
        return toResponse(state);
    }

    @Transactional
    public UiStateResponse saveState(String key, Map<String, Object> value) {
        requireValidKey(key);
        requireValueWithinLimit(value);
        Long personId = currentPersonService.resolveCurrentPerson().getId();
        UserUiState state = userUiStateRepository.findById(new UserUiStateId(personId, key))
                .orElseGet(() -> UserUiState.builder().personId(personId).key(key).build());
        state.setValue(value);
        state.setUpdatedAt(Instant.now(clock));
        return toResponse(userUiStateRepository.save(state));
    }

    private void requireValidKey(String key) {
        if (key == null || !ALLOWED_KEY.matcher(key).matches()) {
            throw new InvalidUiStateKeyException();
        }
    }

    private void requireValueWithinLimit(Map<String, Object> value) {
        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("Valor de estado de interfaz no serializable", exception);
        }
        if (serialized.getBytes(StandardCharsets.UTF_8).length > MAX_VALUE_BYTES) {
            throw new UiStateValueTooLargeException(MAX_VALUE_BYTES);
        }
    }

    private UiStateResponse toResponse(UserUiState state) {
        return new UiStateResponse(state.getKey(), state.getValue(), state.getUpdatedAt());
    }
}
