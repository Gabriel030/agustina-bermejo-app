package com.red_escuela.backend.platform.domain;

public record BrandingCommandOutcome(Long commandId, boolean applied, String rejectionCode) {

    public static BrandingCommandOutcome applied(Long commandId) {
        return new BrandingCommandOutcome(commandId, true, null);
    }

    public static BrandingCommandOutcome rejected(Long commandId, String rejectionCode) {
        return new BrandingCommandOutcome(commandId, false, rejectionCode);
    }
}
