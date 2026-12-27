package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceRoutesQuery;
import com.red_escuela.backend.platform.domain.InstanceRoutesView;

public interface FindInstanceRoutesUseCase {

    InstanceRoutesView findInstanceRoutes(InstanceRoutesQuery query);
}
