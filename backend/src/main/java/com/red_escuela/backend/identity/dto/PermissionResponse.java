package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.Permission;

public record PermissionResponse(String code, String description, boolean fixedToDirector, boolean directorIrrevocable,
                                 boolean sensitive, PermissionActionKind kind) {
    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(permission.getCode(), permission.getDescription(), permission.isFixedToDirector(),
                permission.isDirectorIrrevocable(), permission.isSensitive(), PermissionActionKind.classify(permission.getCode()));
    }
}
