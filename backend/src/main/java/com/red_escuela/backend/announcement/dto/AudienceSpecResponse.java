package com.red_escuela.backend.announcement.dto;

import com.red_escuela.backend.announcement.entity.AudienceQuantifier;
import com.red_escuela.backend.announcement.entity.AudienceSegmentKey;
import com.red_escuela.backend.announcement.entity.AudienceSpec;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.List;

public record AudienceSpecResponse(
        AudienceSegmentKey key,
        List<Integer> instances,
        @Schema(nullable = true) AudienceQuantifier quantifier,
        @Schema(nullable = true) Integer threshold) {

    public static AudienceSpecResponse from(AudienceSpec spec) {
        AudienceSpec resolved = spec == null ? AudienceSpec.wholeSection() : spec;
        List<Integer> instances = resolved.getInstances() == null
                ? List.of()
                : Arrays.stream(resolved.getInstances().split(",")).map(Integer::valueOf).toList();
        return new AudienceSpecResponse(resolved.getKey(), instances, resolved.getQuantifier(), resolved.getThreshold());
    }
}
