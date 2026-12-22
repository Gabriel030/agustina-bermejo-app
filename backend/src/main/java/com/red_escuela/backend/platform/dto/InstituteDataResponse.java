package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteData;

public record InstituteDataResponse(Long id, String name, String webAddress) {

    public static InstituteDataResponse of(InstituteData data) {
        return new InstituteDataResponse(data.id(), data.name(), data.webAddress());
    }
}
