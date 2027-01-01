package com.red_escuela.backend.identity.dto;

import java.util.List;

public record RolePermissionDifference(List<String> added, List<String> removed) {
    public static RolePermissionDifference none() {
        return new RolePermissionDifference(List.of(), List.of());
    }
}
