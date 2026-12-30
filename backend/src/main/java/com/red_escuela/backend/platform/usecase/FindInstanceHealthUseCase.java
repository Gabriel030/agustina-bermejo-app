package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceHealthView;

public interface FindInstanceHealthUseCase {

    InstanceHealthView findInstanceHealth(Long instituteId);
}
