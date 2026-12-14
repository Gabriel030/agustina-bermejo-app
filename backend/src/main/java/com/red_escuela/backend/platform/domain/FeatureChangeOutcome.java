package com.red_escuela.backend.platform.domain;

public record FeatureChangeOutcome(Long changeId, boolean applied, String rejectionCode) {

    public static FeatureChangeOutcome applied(Long changeId) {
        return new FeatureChangeOutcome(changeId, true, null);
    }

    public static FeatureChangeOutcome rejected(Long changeId, String rejectionCode) {
        return new FeatureChangeOutcome(changeId, false, rejectionCode);
    }
}
