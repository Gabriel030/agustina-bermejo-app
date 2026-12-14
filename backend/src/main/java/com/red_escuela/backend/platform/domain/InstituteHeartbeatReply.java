package com.red_escuela.backend.platform.domain;

import java.util.List;

public record InstituteHeartbeatReply(int pollIntervalSeconds, List<DesiredFeatureChange> desired) {

    public InstituteHeartbeatReply {
        desired = desired == null ? List.of() : List.copyOf(desired);
    }
}
