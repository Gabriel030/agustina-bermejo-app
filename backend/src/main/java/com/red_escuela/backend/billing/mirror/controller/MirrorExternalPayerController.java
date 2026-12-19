package com.red_escuela.backend.billing.mirror.controller;

import com.red_escuela.backend.billing.mirror.dto.MarkMirrorExternalPayerRequest;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerMarkResponse;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerOverviewResponse;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerStatusResponse;
import com.red_escuela.backend.billing.mirror.dto.UnmarkMirrorExternalPayerRequest;
import com.red_escuela.backend.billing.mirror.usecase.GetMirrorExternalPayerUseCase;
import com.red_escuela.backend.billing.mirror.usecase.MarkMirrorExternalPayerUseCase;
import com.red_escuela.backend.billing.mirror.usecase.UnmarkMirrorExternalPayerUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.OFF)
public class MirrorExternalPayerController {

    private final GetMirrorExternalPayerUseCase getUseCase;
    private final MarkMirrorExternalPayerUseCase markUseCase;
    private final UnmarkMirrorExternalPayerUseCase unmarkUseCase;

    public MirrorExternalPayerController(GetMirrorExternalPayerUseCase getUseCase, MarkMirrorExternalPayerUseCase markUseCase,
            UnmarkMirrorExternalPayerUseCase unmarkUseCase) {
        this.getUseCase = getUseCase;
        this.markUseCase = markUseCase;
        this.unmarkUseCase = unmarkUseCase;
    }

    @GetMapping("/students/{studentId}/mirror-external-payer")
    @RequiresPermission(code = "billing.manage_mirror_external_payer")
    public MirrorExternalPayerOverviewResponse overview(@PathVariable Long studentId) {
        return getUseCase.getMirrorExternalPayerOverview(studentId);
    }

    @GetMapping("/students/{studentId}/mirror-external-payer/status")
    @RequiresPermission(code = "billing.read_mirror_external_payer_status")
    public MirrorExternalPayerStatusResponse status(@PathVariable Long studentId) {
        return getUseCase.getMirrorExternalPayerStatus(studentId);
    }

    @PutMapping("/students/{studentId}/mirror-external-payer")
    @RequiresPermission(code = "billing.manage_mirror_external_payer")
    public MirrorExternalPayerMarkResponse mark(@PathVariable Long studentId, @Valid @RequestBody MarkMirrorExternalPayerRequest request) {
        return markUseCase.markMirrorExternalPayer(studentId, request);
    }

    @DeleteMapping("/students/{studentId}/mirror-external-payer/{markId}")
    @RequiresPermission(code = "billing.manage_mirror_external_payer")
    public MirrorExternalPayerMarkResponse unmark(@PathVariable Long studentId, @PathVariable Long markId,
            @Valid @RequestBody UnmarkMirrorExternalPayerRequest request) {
        return unmarkUseCase.unmarkMirrorExternalPayer(studentId, markId, request);
    }
}
