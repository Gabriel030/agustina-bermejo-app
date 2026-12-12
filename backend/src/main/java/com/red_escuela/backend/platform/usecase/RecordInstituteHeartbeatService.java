package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.domain.RecordInstituteHeartbeatCommand;
import com.red_escuela.backend.platform.specialist.InstituteCredentialAuthenticator;
import com.red_escuela.backend.platform.specialist.InstituteHeartbeatRecorder;
import com.red_escuela.backend.platform.specialist.InstituteHeartbeatReplier;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RecordInstituteHeartbeatService implements RecordInstituteHeartbeatUseCase {

    private final InstituteCredentialAuthenticator credentialAuthenticator;
    private final InstituteHeartbeatRecorder heartbeatRecorder;
    private final InstituteHeartbeatReplier heartbeatReplier;

    public RecordInstituteHeartbeatService(
            InstituteCredentialAuthenticator credentialAuthenticator,
            InstituteHeartbeatRecorder heartbeatRecorder,
            InstituteHeartbeatReplier heartbeatReplier) {
        this.credentialAuthenticator = credentialAuthenticator;
        this.heartbeatRecorder = heartbeatRecorder;
        this.heartbeatReplier = heartbeatReplier;
    }

    @Override
    public InstituteHeartbeatReply recordInstituteHeartbeat(RecordInstituteHeartbeatCommand command) {
        Long instituteId = credentialAuthenticator.authenticate(command.credential());
        heartbeatRecorder.record(instituteId, command.heartbeat());
        return heartbeatReplier.reply(instituteId);
    }
}
