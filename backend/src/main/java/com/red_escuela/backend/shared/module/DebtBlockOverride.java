package com.red_escuela.backend.shared.module;

import java.util.Objects;

public record DebtBlockOverride(DebtBlockMode mode, Integer cap) {

    public static final DebtBlockOverride GENERAL = new DebtBlockOverride(DebtBlockMode.GENERAL, null);

    public DebtBlockOverride {
        Objects.requireNonNull(mode, "mode");
        if (mode == DebtBlockMode.OWN_CAP) {
            if (cap == null || cap < 0) {
                throw new IllegalArgumentException("El tope propio de deuda es obligatorio y no puede ser negativo");
            }
        } else {
            cap = null;
        }
    }
}
