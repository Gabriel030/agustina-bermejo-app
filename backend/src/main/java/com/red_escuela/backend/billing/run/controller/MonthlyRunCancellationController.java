package com.red_escuela.backend.billing.run.controller;

import com.red_escuela.backend.billing.run.dto.CancelMonthlyRunInvoicesRequest;
import com.red_escuela.backend.billing.run.dto.MonthlyRunCancellationPreviewResponse;
import com.red_escuela.backend.billing.run.dto.MonthlyRunCancellationResponse;
import com.red_escuela.backend.billing.run.usecase.CancelMonthlyRunInvoicesUseCase;
import com.red_escuela.backend.billing.run.usecase.PreviewMonthlyRunCancellationUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/monthly-invoice-runs/{monthlyRunId}")
public class MonthlyRunCancellationController {
    private final PreviewMonthlyRunCancellationUseCase previewUseCase;
    private final CancelMonthlyRunInvoicesUseCase cancelUseCase;

    public MonthlyRunCancellationController(PreviewMonthlyRunCancellationUseCase previewUseCase, CancelMonthlyRunInvoicesUseCase cancelUseCase) {
        this.previewUseCase = previewUseCase;
        this.cancelUseCase = cancelUseCase;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/cancellation-previews")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "billing.preview_monthly_run_cancellation")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "MONTHLY_INVOICE_RUN_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "MONTHLY_RUN_CANCELLATION_NOT_ALLOWED (la corrida es una simulación)")})
    public MonthlyRunCancellationPreviewResponse preview(@PathVariable Long monthlyRunId) {
        return previewUseCase.previewCancellationOfRun(monthlyRunId);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/cancellations")
    @RequiresPermission(code = "billing.cancel_monthly_run_invoices")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "MONTHLY_RUN_CANCELLATION_REASON_INVALID (motivo de 10 a 500 caracteres) o MONTHLY_RUN_CANCELLATION_NOT_CONFIRMED"),
            @ApiResponse(responseCode = "404", description = "MONTHLY_INVOICE_RUN_NOT_FOUND o MONTHLY_RUN_CANCELLATION_PREVIEW_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "MONTHLY_RUN_CANCELLATION_PREVIEW_STALE (las facturas cambiaron desde la vista previa), MONTHLY_RUN_CANCELLATION_PREVIEW_EXPIRED o MONTHLY_RUN_CANCELLATION_NOT_ALLOWED")})
    public MonthlyRunCancellationResponse cancel(@PathVariable Long monthlyRunId, @Valid @RequestBody CancelMonthlyRunInvoicesRequest request) {
        return cancelUseCase.cancelInvoicesOfRun(monthlyRunId, request);
    }
}
