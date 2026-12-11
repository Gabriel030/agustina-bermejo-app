package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;

import java.util.List;

public record InstituteHeartbeatResponse(int pollIntervalSeconds, List<DesiredFeatureChangeResponse> desired) {

    public static InstituteHeartbeatResponse of(InstituteHeartbeatReply reply) {
        return new InstituteHeartbeatResponse(reply.pollIntervalSeconds(), reply.desired().stream().map(DesiredFeatureChangeResponse::of).toList());
    }
}
