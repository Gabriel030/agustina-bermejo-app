package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.InstituteOverview;
import com.red_escuela.backend.platform.specialist.InstituteOverviewReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListInstitutesService implements ListInstitutesUseCase {

    private final InstituteOverviewReader overviewReader;

    public ListInstitutesService(InstituteOverviewReader overviewReader) {
        this.overviewReader = overviewReader;
    }

    @Override
    public List<InstituteOverview> listInstitutes() {
        return overviewReader.readAll();
    }

    @Override
    public List<InstituteOverview> listInstitutesIn(InstituteEnvironment environment) {
        return overviewReader.readIn(environment);
    }
}
