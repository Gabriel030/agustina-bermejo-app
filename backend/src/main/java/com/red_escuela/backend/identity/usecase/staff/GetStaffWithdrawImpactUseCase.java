package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.StaffWithdrawImpactResponse;

public interface GetStaffWithdrawImpactUseCase {
    StaffWithdrawImpactResponse get(Long personId);
}
