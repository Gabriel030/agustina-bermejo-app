package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.api.TeachingAssignmentKind;

public record StaffTeachingAssignmentResponse(TeachingAssignmentKind kind, Long referenceId, String label) {
}
