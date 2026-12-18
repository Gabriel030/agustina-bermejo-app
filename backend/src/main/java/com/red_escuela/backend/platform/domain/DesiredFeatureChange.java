package com.red_escuela.backend.platform.domain;

public record DesiredFeatureChange(Long changeId, String code, boolean enabled, String reason) {
}
