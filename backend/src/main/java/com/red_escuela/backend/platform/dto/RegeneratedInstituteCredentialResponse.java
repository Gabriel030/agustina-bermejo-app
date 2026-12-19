package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.RegeneratedInstituteCredential;

public record RegeneratedInstituteCredentialResponse(Long instituteId, String credential) {

    public static RegeneratedInstituteCredentialResponse of(RegeneratedInstituteCredential regenerated) {
        return new RegeneratedInstituteCredentialResponse(regenerated.instituteId(), regenerated.credential());
    }

    @Override
    public String toString() {
        return "RegeneratedInstituteCredentialResponse[instituteId=" + instituteId + "]";
    }
}
