package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;

public record InstituteHeartbeatResponse(int pollIntervalSeconds) {

    public static InstituteHeartbeatResponse of(InstituteHeartbeatReply reply) {
        return new InstituteHeartbeatResponse(reply.pollIntervalSeconds());
    }
}
