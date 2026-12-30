package com.red_escuela.backend.identity.dto;

import java.util.List;

public record StaffRoleChangeImpactResponse(
        List<String> fromRoles,
        List<String> toRoles,
        List<PermissionResponse> gainedPermissions,
        List<PermissionResponse> lostPermissions,
        int teachingAssignmentCount,
        List<StaffTeachingAssignmentResponse> teachingAssignments) {
}
