package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class InstituteHeartbeatReplier {

    private final int pollIntervalSeconds;

    public InstituteHeartbeatReplier(@Value("${app.platform.panel.poll-interval-seconds:300}") int pollIntervalSeconds) {
        this.pollIntervalSeconds = pollIntervalSeconds;
    }

    public InstituteHeartbeatReply reply() {
        return new InstituteHeartbeatReply(pollIntervalSeconds);
    }
}
