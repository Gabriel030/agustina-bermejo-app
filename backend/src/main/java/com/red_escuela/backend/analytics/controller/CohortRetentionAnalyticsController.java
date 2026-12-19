package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.analytics.dto.CohortRetentionResponse;
import com.red_escuela.backend.analytics.usecase.cohortretention.ReadCohortRetentionCommand;
import com.red_escuela.backend.analytics.usecase.cohortretention.ReadCohortRetentionUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.ANALYTICS)
@RequestMapping("/analytics/cohort-retention")
public class CohortRetentionAnalyticsController {

    private final ReadCohortRetentionUseCase readCohortRetentionUseCase;

    public CohortRetentionAnalyticsController(ReadCohortRetentionUseCase readCohortRetentionUseCase) {
        this.readCohortRetentionUseCase = readCohortRetentionUseCase;
    }

    @GetMapping
    @Operation(description = "Una fila por cohorte, de la más reciente a la más antigua. Cada inscripción a la carrera cae en un solo resultado: graduated (inscripción completada), droppedOut (baja del alumno con motivo ABANDONO, o inscripción activa sin cursar en los dos últimos períodos cerrados ni en uno vigente), otherWithdrawn (otra baja) o active. retentionPercent = (enrolled - droppedOut) / enrolled, en puntos; null si la cohorte no tiene inscripciones. includesImportedData indica que alguna inscripción pertenece a un alumno importado del legajo anterior; insufficientData, que la cohorte tiene menos de 10 inscripciones y sus tasas no son confiables.")
    @RequiresPermission(code = "analytics.read_cohort_retention")
    public CohortRetentionResponse readCohortRetention(@RequestParam(required = false) Long programId) {
        return readCohortRetentionUseCase.read(new ReadCohortRetentionCommand(programId));
    }
}
