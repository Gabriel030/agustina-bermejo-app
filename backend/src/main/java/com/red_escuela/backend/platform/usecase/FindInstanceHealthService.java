package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceHealthView;
import com.red_escuela.backend.platform.specialist.InstanceHealthReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FindInstanceHealthService implements FindInstanceHealthUseCase {

    private final InstanceHealthReader healthReader;

    public FindInstanceHealthService(InstanceHealthReader healthReader) {
        this.healthReader = healthReader;
    }

    @Override
    public InstanceHealthView findInstanceHealth(Long instituteId) {
        return healthReader.read(instituteId);
    }
}
