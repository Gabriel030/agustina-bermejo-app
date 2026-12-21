package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.analytics.dto.CombinedRiskResponse;
import com.red_escuela.backend.analytics.usecase.combinedrisk.ReadCombinedRiskCommand;
import com.red_escuela.backend.analytics.usecase.combinedrisk.ReadCombinedRiskUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.ANALYTICS)
@RequestMapping("/analytics/combined-risk")
public class CombinedRiskAnalyticsController {

    private final ReadCombinedRiskUseCase readCombinedRiskUseCase;

    public CombinedRiskAnalyticsController(ReadCombinedRiskUseCase readCombinedRiskUseCase) {
        this.readCombinedRiskUseCase = readCombinedRiskUseCase;
    }

    @GetMapping
    @Operation(description = "Alumnos con dos o más señales de riesgo en el período: ATTENDANCE (asistencia en riesgo, libre o cerca del límite), FAILED_SUBJECTS (dos o más materias desaprobadas en el período), NO_ACTIVITY (con clases dictadas en los últimos 30 días y sin asistencia ni nota cargada) y OVERDUE_DEBT (cuota vencida impaga; solo se evalúa con la facturación en modo completo, y nunca devuelve montos). Sin termId usa el período más reciente ya iniciado. Ordenado por cantidad de señales descendente y luego por apellido y nombre. No avisa al tutor de menores.")
    @RequiresPermission(code = "analytics.read_combined_risk")
    public CombinedRiskResponse listCombinedRisk(@RequestParam(required = false) Long programId,
                                                 @RequestParam(required = false) Long termId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return readCombinedRiskUseCase.read(new ReadCombinedRiskCommand(programId, termId, page, size));
    }
}
