package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.analytics.dto.CohortRetentionResponse;
import com.red_escuela.backend.analytics.usecase.cohortretention.ExportCohortRetentionCommand;
import com.red_escuela.backend.analytics.usecase.cohortretention.ExportCohortRetentionUseCase;
import com.red_escuela.backend.analytics.usecase.cohortretention.ReadCohortRetentionCommand;
import com.red_escuela.backend.analytics.usecase.cohortretention.ReadCohortRetentionUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.export.ExportedFileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.ANALYTICS)
@RequestMapping("/analytics/cohort-retention")
public class CohortRetentionAnalyticsController {

    private final ReadCohortRetentionUseCase readCohortRetentionUseCase;
    private final ExportCohortRetentionUseCase exportCohortRetentionUseCase;

    public CohortRetentionAnalyticsController(ReadCohortRetentionUseCase readCohortRetentionUseCase,
                                             ExportCohortRetentionUseCase exportCohortRetentionUseCase) {
        this.readCohortRetentionUseCase = readCohortRetentionUseCase;
        this.exportCohortRetentionUseCase = exportCohortRetentionUseCase;
    }

    @GetMapping("/export")
    @Operation(description = "CSV de la retención por cohorte con el mismo filtro y permiso que la consulta; incluye el tiempo a egreso. Deja una fila en el registro de auditoría con quién exportó, cuándo y con qué filtros.")
    @ApiResponse(responseCode = "200", content = @Content(mediaType = "text/csv", schema = @Schema(type = "string")))
    @RequiresPermission(code = "analytics.read_cohort_retention")
    public ResponseEntity<byte[]> exportCohortRetention(@RequestParam(required = false) Long programId) {
        return ExportedFileResponse.of(exportCohortRetentionUseCase.export(new ExportCohortRetentionCommand(programId)));
    }

    @GetMapping
    @Operation(description = "Una fila por cohorte, de la más reciente a la más antigua. Cada inscripción a la carrera cae en un solo resultado: graduated (inscripción completada), droppedOut (deserción: baja registrada de la inscripción o del alumno por abandono, o inscripción activa sin cursar en los dos últimos períodos cerrados ni en uno vigente) o active. otherWithdrawn quedó en desuso y siempre vale 0: toda baja registrada cuenta como deserción. retentionPercent = (enrolled - droppedOut) / enrolled, en puntos; null si la cohorte no tiene inscripciones. includesImportedData indica que alguna inscripción pertenece a un alumno importado del legajo anterior; insufficientData, que la cohorte tiene menos de 10 inscripciones y sus tasas no son confiables.")
    @RequiresPermission(code = "analytics.read_cohort_retention")
    public CohortRetentionResponse readCohortRetention(@RequestParam(required = false) Long programId) {
        return readCohortRetentionUseCase.read(new ReadCohortRetentionCommand(programId));
    }
}
