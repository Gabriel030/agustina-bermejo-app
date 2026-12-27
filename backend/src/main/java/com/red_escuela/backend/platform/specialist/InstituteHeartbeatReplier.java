package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class InstituteHeartbeatReplier {

    private final InstituteFeatureChangeResolver changeResolver;
    private final InstituteAdminCommandResolver adminCommandResolver;
    private final InstituteBrandingCommandResolver brandingCommandResolver;
    private final int pollIntervalSeconds;

    public InstituteHeartbeatReplier(
            InstituteFeatureChangeResolver changeResolver,
            InstituteAdminCommandResolver adminCommandResolver,
            InstituteBrandingCommandResolver brandingCommandResolver,
            @Value("${app.platform.panel.poll-interval-seconds:300}") int pollIntervalSeconds) {
        this.changeResolver = changeResolver;
        this.adminCommandResolver = adminCommandResolver;
        this.brandingCommandResolver = brandingCommandResolver;
        this.pollIntervalSeconds = pollIntervalSeconds;
    }

    public InstituteHeartbeatReply reply(Long instituteId) {
        return new InstituteHeartbeatReply(
                pollIntervalSeconds,
                changeResolver.desiredFor(instituteId),
                adminCommandResolver.desiredFor(instituteId),
                brandingCommandResolver.desiredFor(instituteId));
    }
}
