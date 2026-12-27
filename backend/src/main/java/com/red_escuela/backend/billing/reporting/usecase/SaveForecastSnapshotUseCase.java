package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;

public interface SaveForecastSnapshotUseCase {

    SavedForecastSnapshot saveForecastSnapshot(SaveForecastSnapshotCommand command);
}
