package com.red_escuela.backend.platform.domain;

import java.util.List;

public record InstituteHeartbeatReply(int pollIntervalSeconds, List<DesiredFeatureChange> desired, List<DesiredAdminCommand> adminCommands) {

    public InstituteHeartbeatReply {
        desired = desired == null ? List.of() : List.copyOf(desired);
        adminCommands = adminCommands == null ? List.of() : List.copyOf(adminCommands);
    }

    public InstituteHeartbeatReply(int pollIntervalSeconds, List<DesiredFeatureChange> desired) {
        this(pollIntervalSeconds, desired, List.of());
    }
}
