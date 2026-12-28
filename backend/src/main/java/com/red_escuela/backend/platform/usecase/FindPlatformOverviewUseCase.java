package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.PlatformOverview;

public interface FindPlatformOverviewUseCase {

    PlatformOverview findPlatformOverview(InstituteEnvironment environment);
}
