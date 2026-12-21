package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.InstituteOverview;

import java.util.List;

public interface ListInstitutesUseCase {

    List<InstituteOverview> listInstitutes();

    List<InstituteOverview> listInstitutesIn(InstituteEnvironment environment);
}
