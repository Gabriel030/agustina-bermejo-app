package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.analytics.dto.AttendanceRiskCountResponse;
import com.red_escuela.backend.analytics.dto.AttendanceRiskItemResponse;
import com.red_escuela.backend.attendance.api.AttendanceRiskSort;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;
import com.red_escuela.backend.analytics.usecase.attendancerisk.CountAttendanceRiskCommand;
import com.red_escuela.backend.analytics.usecase.attendancerisk.CountAttendanceRiskUseCase;
import com.red_escuela.backend.analytics.usecase.attendancerisk.ListAttendanceRiskCommand;
import com.red_escuela.backend.analytics.usecase.attendancerisk.ListAttendanceRiskUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.ANALYTICS)
@RequestMapping("/analytics/attendance-risk")
public class AttendanceRiskAnalyticsController {

    private final ListAttendanceRiskUseCase listAttendanceRiskUseCase;
    private final CountAttendanceRiskUseCase countAttendanceRiskUseCase;

    public AttendanceRiskAnalyticsController(ListAttendanceRiskUseCase listAttendanceRiskUseCase,
                                             CountAttendanceRiskUseCase countAttendanceRiskUseCase) {
        this.listAttendanceRiskUseCase = listAttendanceRiskUseCase;
        this.countAttendanceRiskUseCase = countAttendanceRiskUseCase;
    }

    @GetMapping
    @Operation(description = "Sin sort: ordenado por porcentaje de inasistencias descendente y, a igual porcentaje, por enrollmentId ascendente. Con sort (STUDENT, SUBJECT, PROGRAM, ABSENCES, LAST_CLASS o STATUS) ordena por esa columna, ascendente salvo descending=true. La búsqueda q alcanza alumno, DNI, materia, comisión y carrera. El filtro status es opcional: FREE (libre) o NEAR_LIMIT (cerca del límite, sin superarlo); sin status devuelve ambos.")
    @RequiresPermission(code = "analytics.read_attendance_risk")
    public PageResponse<AttendanceRiskItemResponse> listAttendanceRisk(@RequestParam(required = false) Long programId,
                                                                       @RequestParam(required = false) Long termId,
                                                                       @RequestParam(required = false) AttendanceRiskStatus status,
                                                                       @RequestParam(required = false) String q,
                                                                       @RequestParam(required = false) AttendanceRiskSort sort,
                                                                       @RequestParam(defaultValue = "false") boolean descending,
                                                                       @RequestParam(defaultValue = "0") int page,
                                                                       @RequestParam(defaultValue = "20") int size) {
        return listAttendanceRiskUseCase.list(new ListAttendanceRiskCommand(programId, termId, status, q, sort, descending, page, size));
    }

    @GetMapping("/count")
    @Operation(description = "El filtro status es opcional: con FREE solo cuenta libres; con NEAR_LIMIT solo los cercanos al límite; sin status cuenta ambos.")
    @RequiresPermission(code = "analytics.read_attendance_risk")
    public AttendanceRiskCountResponse countAttendanceRisk(@RequestParam(required = false) Long programId,
                                                           @RequestParam(required = false) Long termId,
                                                           @RequestParam(required = false) AttendanceRiskStatus status) {
        return countAttendanceRiskUseCase.count(new CountAttendanceRiskCommand(programId, termId, status));
    }
}
