package com.red_escuela.backend.website.dto;

import com.red_escuela.backend.website.domain.ServiceKeyScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IssueServiceApiKeyRequest(@NotBlank @Size(max = 100) String name, @NotNull ServiceKeyScope scope) {
}
