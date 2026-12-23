package com.red_escuela.backend.platform.domain;

import java.util.List;

public record InstituteHeartbeatReply(
        int pollIntervalSeconds,
        List<DesiredFeatureChange> desired,
        List<DesiredAdminCommand> adminCommands,
        List<DesiredBrandingCommand> brandingCommands) {

    public InstituteHeartbeatReply {
        desired = desired == null ? List.of() : List.copyOf(desired);
        adminCommands = adminCommands == null ? List.of() : List.copyOf(adminCommands);
        brandingCommands = brandingCommands == null ? List.of() : List.copyOf(brandingCommands);
    }

    public InstituteHeartbeatReply(int pollIntervalSeconds, List<DesiredFeatureChange> desired, List<DesiredAdminCommand> adminCommands) {
        this(pollIntervalSeconds, desired, adminCommands, List.of());
    }

    public InstituteHeartbeatReply(int pollIntervalSeconds, List<DesiredFeatureChange> desired) {
        this(pollIntervalSeconds, desired, List.of(), List.of());
    }
}
