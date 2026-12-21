package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteAdminsView;

public interface ListInstituteAdminsUseCase {

    InstituteAdminsView listInstituteAdmins(Long instituteId);
}
