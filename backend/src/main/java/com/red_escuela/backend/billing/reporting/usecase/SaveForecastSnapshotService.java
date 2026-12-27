package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.reporting.domain.ForecastRequest;
import com.red_escuela.backend.billing.reporting.domain.ForecastResult;
import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;
import com.red_escuela.backend.billing.reporting.service.BillingForecastAssembler;
import com.red_escuela.backend.billing.reporting.service.ForecastSnapshotReader;
import com.red_escuela.backend.billing.reporting.service.ForecastSnapshotRecorder;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.time.ApplicationTime;

@UseCase
public class SaveForecastSnapshotService implements SaveForecastSnapshotUseCase {

    private static final int SNAPSHOT_MONTHS = 12;

    private final BillingForecastAssembler forecastAssembler;
    private final BillingActorResolver actorResolver;
    private final ForecastSnapshotRecorder snapshotRecorder;
    private final ForecastSnapshotReader snapshotReader;

    public SaveForecastSnapshotService(BillingForecastAssembler forecastAssembler, BillingActorResolver actorResolver,
                                       ForecastSnapshotRecorder snapshotRecorder, ForecastSnapshotReader snapshotReader) {
        this.forecastAssembler = forecastAssembler;
        this.actorResolver = actorResolver;
        this.snapshotRecorder = snapshotRecorder;
        this.snapshotReader = snapshotReader;
    }

    @Override
    public SavedForecastSnapshot saveForecastSnapshot(SaveForecastSnapshotCommand command) {
        ForecastRequest request = new ForecastRequest(null, SNAPSHOT_MONTHS, command.currency(), command.programId(), command.courseId(),
                command.moraPercent(), command.dropPercent(), command.scheduledIncreases());
        ForecastResult forecast = forecastAssembler.assembleForecast(request);
        Long savedById = actorResolver.currentPersonId();
        Long snapshotId = snapshotRecorder.recordForecastSnapshot(forecast, command.programId(), command.courseId(), savedById, ApplicationTime.now());
        return snapshotReader.findSnapshot(snapshotId).orElseThrow();
    }
}
