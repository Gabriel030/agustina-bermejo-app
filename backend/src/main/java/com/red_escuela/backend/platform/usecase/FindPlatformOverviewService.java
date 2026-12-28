package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.PlatformOverview;
import com.red_escuela.backend.platform.specialist.PlatformOverviewReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FindPlatformOverviewService implements FindPlatformOverviewUseCase {

    private final PlatformOverviewReader overviewReader;

    public FindPlatformOverviewService(PlatformOverviewReader overviewReader) {
        this.overviewReader = overviewReader;
    }

    @Override
    public PlatformOverview findPlatformOverview(InstituteEnvironment environment) {
        return overviewReader.read(environment);
    }
}
