package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.StaffRoleChangeImpactResponse;

public interface GetStaffRoleChangeImpactUseCase {
    StaffRoleChangeImpactResponse get(String fromRole, String toRole, Long personId);
}
