package com.red_escuela.backend.identity.dto;

import java.util.List;

public record StaffWithdrawImpactResponse(
        int teachingAssignmentCount,
        List<StaffTeachingAssignmentResponse> teachingAssignments,
        int preceptorAssignmentCount) {
}
