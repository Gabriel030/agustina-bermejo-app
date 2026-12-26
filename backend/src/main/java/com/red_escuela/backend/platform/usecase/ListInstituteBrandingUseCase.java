package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteBrandingStatus;

import java.util.List;

public interface ListInstituteBrandingUseCase {

    List<InstituteBrandingStatus> listInstituteBranding(Long instituteId);
}
