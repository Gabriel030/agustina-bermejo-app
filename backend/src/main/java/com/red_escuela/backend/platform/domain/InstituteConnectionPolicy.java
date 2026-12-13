package com.red_escuela.backend.platform.domain;

import java.time.Duration;
import java.time.LocalDateTime;

public record InstituteConnectionPolicy(Duration offlineAfter) {

    public InstituteConnectionState stateOf(LocalDateTime lastSeenAt, LocalDateTime now) {
        if (lastSeenAt == null) {
            return InstituteConnectionState.NEVER_CONNECTED;
        }
        if (lastSeenAt.plus(offlineAfter).isBefore(now)) {
            return InstituteConnectionState.OFFLINE;
        }
        return InstituteConnectionState.CONNECTED;
    }
}
