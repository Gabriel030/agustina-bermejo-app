package com.red_escuela.backend.platform.domain;

public record RecordInstituteHeartbeatCommand(String credential, InstituteHeartbeat heartbeat) {

    @Override
    public String toString() {
        return "RecordInstituteHeartbeatCommand[heartbeat=" + heartbeat + "]";
    }
}
