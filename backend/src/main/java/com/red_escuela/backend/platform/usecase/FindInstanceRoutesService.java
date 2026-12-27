package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceRoutesQuery;
import com.red_escuela.backend.platform.domain.InstanceRoutesView;
import com.red_escuela.backend.platform.specialist.InstanceRouteTrafficReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FindInstanceRoutesService implements FindInstanceRoutesUseCase {

    private final InstanceRouteTrafficReader routeTrafficReader;

    public FindInstanceRoutesService(InstanceRouteTrafficReader routeTrafficReader) {
        this.routeTrafficReader = routeTrafficReader;
    }

    @Override
    public InstanceRoutesView findInstanceRoutes(InstanceRoutesQuery query) {
        return routeTrafficReader.read(query);
    }
}
