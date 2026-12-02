package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.ChangeStaffRoleRequest;

public record ChangeStaffRoleCommand(Long personId, ChangeStaffRoleRequest request) {
}
