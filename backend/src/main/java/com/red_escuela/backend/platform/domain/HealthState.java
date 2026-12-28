package com.red_escuela.backend.platform.domain;

public enum HealthState {
    OK(0, false),
    WARNING(1, true),
    CRITICAL(2, true),
    STALE(1, true),
    OFFLINE(3, true),
    NEVER(-1, false);

    private final int gaugeValue;
    private final boolean needsAttention;

    HealthState(int gaugeValue, boolean needsAttention) {
        this.gaugeValue = gaugeValue;
        this.needsAttention = needsAttention;
    }

    public int gaugeValue() {
        return gaugeValue;
    }

    public boolean needsAttention() {
        return needsAttention;
    }

    public boolean isSignalLevel() {
        return this == OK || this == WARNING || this == CRITICAL;
    }
}
