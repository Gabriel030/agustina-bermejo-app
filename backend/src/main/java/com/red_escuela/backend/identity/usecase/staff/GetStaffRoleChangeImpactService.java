package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.StaffRoleChangeImpactResponse;
import com.red_escuela.backend.identity.service.StaffRoleChangeImpactReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetStaffRoleChangeImpactService implements GetStaffRoleChangeImpactUseCase {
    private final StaffRoleChangeImpactReader staffRoleChangeImpactReader;

    public GetStaffRoleChangeImpactService(StaffRoleChangeImpactReader staffRoleChangeImpactReader) {
        this.staffRoleChangeImpactReader = staffRoleChangeImpactReader;
    }

    @Override
    public StaffRoleChangeImpactResponse get(String fromRole, String toRole, Long personId) {
        return staffRoleChangeImpactReader.read(fromRole, toRole, personId);
    }
}
