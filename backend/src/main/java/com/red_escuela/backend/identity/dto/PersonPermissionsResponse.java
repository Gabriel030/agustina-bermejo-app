package com.red_escuela.backend.identity.dto;

import java.util.List;

public record PersonPermissionsResponse(String role, List<PersonPermissionItemResponse> permissions) {
}
