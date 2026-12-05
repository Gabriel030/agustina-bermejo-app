package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.analytics.dto.AttendanceRiskCountResponse;
import com.red_escuela.backend.analytics.dto.AttendanceRiskItemResponse;
import com.red_escuela.backend.analytics.usecase.attendancerisk.CountAttendanceRiskCommand;
import com.red_escuela.backend.analytics.usecase.attendancerisk.CountAttendanceRiskUseCase;
import com.red_escuela.backend.analytics.usecase.attendancerisk.ListAttendanceRiskCommand;
import com.red_escuela.backend.analytics.usecase.attendancerisk.ListAttendanceRiskUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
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
    @RequiresPermission(code = "analytics.read_attendance_risk", legacyRoles = "ROLE_DIRECTOR,ROLE_ADMINISTRATIVO,ROLE_PRECEPTOR")
    public PageResponse<AttendanceRiskItemResponse> listAttendanceRisk(@RequestParam(required = false) Long programId,
                                                                       @RequestParam(required = false) Long termId,
                                                                       @RequestParam(defaultValue = "0") int page,
                                                                       @RequestParam(defaultValue = "20") int size) {
        return listAttendanceRiskUseCase.list(new ListAttendanceRiskCommand(programId, termId, page, size));
    }

    @GetMapping("/count")
    @RequiresPermission(code = "analytics.read_attendance_risk", legacyRoles = "ROLE_DIRECTOR,ROLE_ADMINISTRATIVO,ROLE_PRECEPTOR")
    public AttendanceRiskCountResponse countAttendanceRisk(@RequestParam(required = false) Long programId,
                                                           @RequestParam(required = false) Long termId) {
        return countAttendanceRiskUseCase.count(new CountAttendanceRiskCommand(programId, termId));
    }
}
