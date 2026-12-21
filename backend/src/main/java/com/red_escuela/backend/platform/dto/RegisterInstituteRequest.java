package com.red_escuela.backend.platform.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterInstituteRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 255) @Pattern(regexp = "^https?://\\S+$") String webAddress,
        @Valid CreateInstituteAdminRequest firstAdmin) {
}
