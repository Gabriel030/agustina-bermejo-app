package com.red_escuela.backend.identity.usecase.staff;

import java.util.List;
import com.red_escuela.backend.identity.dto.StaffRoleChangeImpactResponse;

public interface GetStaffRoleChangeImpactUseCase {
    StaffRoleChangeImpactResponse get(List<String> fromRoles, List<String> toRoles, Long personId);
}
