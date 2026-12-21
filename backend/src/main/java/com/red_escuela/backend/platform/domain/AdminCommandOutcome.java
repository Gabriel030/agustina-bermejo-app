package com.red_escuela.backend.platform.domain;

public record AdminCommandOutcome(Long commandId, boolean applied, String rejectionCode) {

    public static AdminCommandOutcome applied(Long commandId) {
        return new AdminCommandOutcome(commandId, true, null);
    }

    public static AdminCommandOutcome rejected(Long commandId, String rejectionCode) {
        return new AdminCommandOutcome(commandId, false, rejectionCode);
    }
}
