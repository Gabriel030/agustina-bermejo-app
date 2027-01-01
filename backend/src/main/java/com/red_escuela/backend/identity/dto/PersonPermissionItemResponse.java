package com.red_escuela.backend.identity.dto;

public record PersonPermissionItemResponse(
        String code,
        String module,
        String description,
        boolean sensitive,
        PersonPermissionSource source,
        PersonPermissionExtensionResponse extension) {
}
