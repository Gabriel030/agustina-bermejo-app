package com.red_escuela.backend.identity.dto;

import java.util.List;

public record StaffRoleChangeImpactResponse(
        String fromRole,
        String toRole,
        List<PermissionResponse> gainedPermissions,
        List<PermissionResponse> lostPermissions,
        int teachingAssignmentCount,
        List<StaffTeachingAssignmentResponse> teachingAssignments) {
}
