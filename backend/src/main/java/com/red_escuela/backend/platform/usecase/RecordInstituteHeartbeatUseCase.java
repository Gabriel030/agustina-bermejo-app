package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.domain.RecordInstituteHeartbeatCommand;

public interface RecordInstituteHeartbeatUseCase {

    InstituteHeartbeatReply recordInstituteHeartbeat(RecordInstituteHeartbeatCommand command);
}
