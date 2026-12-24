package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListForecastSnapshotsUseCase {

    PageResponse<SavedForecastSnapshot> listForecastSnapshots(ListForecastSnapshotsCommand command);
}
