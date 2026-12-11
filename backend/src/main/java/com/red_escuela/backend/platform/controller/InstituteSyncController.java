package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.domain.RecordInstituteHeartbeatCommand;
import com.red_escuela.backend.platform.dto.InstituteHeartbeatRequest;
import com.red_escuela.backend.platform.dto.InstituteHeartbeatResponse;
import com.red_escuela.backend.platform.usecase.RecordInstituteHeartbeatUseCase;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InstituteSyncController {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";

    private final RecordInstituteHeartbeatUseCase recordHeartbeat;

    public InstituteSyncController(RecordInstituteHeartbeatUseCase recordHeartbeat) {
        this.recordHeartbeat = recordHeartbeat;
    }

    @PostMapping("/platform-sync/heartbeat")
    public InstituteHeartbeatResponse heartbeat(
            @RequestHeader(value = CREDENTIAL_HEADER, required = false) String credential,
            @Valid @RequestBody InstituteHeartbeatRequest request) {
        return InstituteHeartbeatResponse.of(recordHeartbeat.recordInstituteHeartbeat(new RecordInstituteHeartbeatCommand(credential, request.toDomain())));
    }
}
