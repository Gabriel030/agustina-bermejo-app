package com.red_escuela.backend.notification.delivery.domain;

import java.util.Objects;

public record ScopedDispatchSettings(EmailDispatchWindow window, String capScope, int dailyCap) {

    public ScopedDispatchSettings {
        Objects.requireNonNull(window, "window");
    }
}
