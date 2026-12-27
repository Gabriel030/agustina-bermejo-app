package com.red_escuela.backend.billing.reporting.controller;

import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;
import com.red_escuela.backend.billing.reporting.dto.ForecastSnapshotResponse;
import com.red_escuela.backend.billing.reporting.dto.SaveForecastSnapshotRequest;
import com.red_escuela.backend.billing.reporting.usecase.ListForecastSnapshotsCommand;
import com.red_escuela.backend.billing.reporting.usecase.ListForecastSnapshotsUseCase;
import com.red_escuela.backend.billing.reporting.usecase.SaveForecastSnapshotCommand;
import com.red_escuela.backend.billing.reporting.usecase.SaveForecastSnapshotUseCase;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Optional;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/billing/forecast/snapshots")
public class BillingForecastSnapshotController {

    private final SaveForecastSnapshotUseCase saveForecastSnapshot;
    private final ListForecastSnapshotsUseCase listForecastSnapshots;

    public BillingForecastSnapshotController(SaveForecastSnapshotUseCase saveForecastSnapshot, ListForecastSnapshotsUseCase listForecastSnapshots) {
        this.saveForecastSnapshot = saveForecastSnapshot;
        this.listForecastSnapshots = listForecastSnapshots;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermissionWithoutInheritance(code = "billing.save_forecast_snapshot")
    public ForecastSnapshotResponse saveSnapshot(@Valid @RequestBody SaveForecastSnapshotRequest request) {
        SavedForecastSnapshot snapshot = saveForecastSnapshot.saveForecastSnapshot(new SaveForecastSnapshotCommand(request.currency(), request.programId(),
                request.courseId(), pointsOf(request.moraPercent()), pointsOf(request.dropPercent()), request.scheduledIncreases()));
        return ForecastSnapshotResponse.from(snapshot);
    }

    @GetMapping
    @RequiresPermission(code = "billing.read_billing_metrics")
    public PageResponse<ForecastSnapshotResponse> listSnapshots(@RequestParam(required = false) Currency currency,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        PageResponse<SavedForecastSnapshot> snapshots = listForecastSnapshots.listForecastSnapshots(new ListForecastSnapshotsCommand(currency, page, size));
        return new PageResponse<>(snapshots.items().stream().map(ForecastSnapshotResponse::from).toList(), snapshots.page(), snapshots.size(),
                snapshots.totalElements());
    }

    private static BigDecimal pointsOf(Percentage percentage) {
        return Optional.ofNullable(percentage).map(Percentage::points).orElse(null);
    }
}
