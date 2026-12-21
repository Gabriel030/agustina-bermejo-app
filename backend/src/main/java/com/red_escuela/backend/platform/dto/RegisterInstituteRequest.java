package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;

public record RegisterInstituteRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 255) @Pattern(regexp = "^https?://\\S+$") String webAddress,
        @Nullable InstituteEnvironment environment,
        @Nullable @Size(max = 60) @Pattern(regexp = "^[A-Za-z0-9._-]*$") String hostLabel,
        @Nullable @Valid CreateInstituteAdminRequest firstAdmin) {

    public RegisterInstituteRequest {
        environment = environment == null ? InstituteEnvironment.PROD : environment;
    }
}
