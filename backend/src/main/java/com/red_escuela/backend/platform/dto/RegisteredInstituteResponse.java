package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.RegisteredInstitute;

public record RegisteredInstituteResponse(InstituteOverviewResponse institute, String credential) {

    public static RegisteredInstituteResponse of(RegisteredInstitute registered) {
        return new RegisteredInstituteResponse(InstituteOverviewResponse.of(registered.institute()), registered.credential());
    }

    @Override
    public String toString() {
        return "RegisteredInstituteResponse[institute=" + institute + "]";
    }
}
