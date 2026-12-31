package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.StaffWithdrawImpactResponse;
import com.red_escuela.backend.identity.service.StaffWithdrawImpactReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetStaffWithdrawImpactService implements GetStaffWithdrawImpactUseCase {
    private final StaffWithdrawImpactReader staffWithdrawImpactReader;

    public GetStaffWithdrawImpactService(StaffWithdrawImpactReader staffWithdrawImpactReader) {
        this.staffWithdrawImpactReader = staffWithdrawImpactReader;
    }

    @Override
    public StaffWithdrawImpactResponse get(Long personId) {
        return staffWithdrawImpactReader.read(personId);
    }
}
