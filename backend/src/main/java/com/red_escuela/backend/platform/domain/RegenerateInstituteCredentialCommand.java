package com.red_escuela.backend.platform.domain;

public record RegenerateInstituteCredentialCommand(Long instituteId, String reason) {
}
