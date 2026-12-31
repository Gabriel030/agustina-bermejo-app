package com.red_escuela.backend.identity.usecase.staff;

import java.util.List;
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
    public StaffRoleChangeImpactResponse get(List<String> fromRoles, List<String> toRoles, Long personId) {
        return staffRoleChangeImpactReader.read(fromRoles, toRoles, personId);
    }
}
