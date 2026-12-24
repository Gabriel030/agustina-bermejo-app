package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;
import com.red_escuela.backend.billing.reporting.service.ForecastSnapshotReader;
import com.red_escuela.backend.billing.reporting.service.MetricCurrencyResolver;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListForecastSnapshotsService implements ListForecastSnapshotsUseCase {

    private final MetricCurrencyResolver currencyResolver;
    private final ForecastSnapshotReader snapshotReader;

    public ListForecastSnapshotsService(MetricCurrencyResolver currencyResolver, ForecastSnapshotReader snapshotReader) {
        this.currencyResolver = currencyResolver;
        this.snapshotReader = snapshotReader;
    }

    @Override
    public PageResponse<SavedForecastSnapshot> listForecastSnapshots(ListForecastSnapshotsCommand command) {
        Currency currency = currencyResolver.resolve(command.currency());
        return snapshotReader.findSnapshotsPage(currency, command.page(), command.size());
    }
}
