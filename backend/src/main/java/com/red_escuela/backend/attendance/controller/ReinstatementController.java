package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.attendance.dto.ReinstateEnrollmentRequest;
import com.red_escuela.backend.attendance.dto.ReinstatementResponse;
import com.red_escuela.backend.attendance.dto.ReinstatementSettingResponse;
import com.red_escuela.backend.attendance.dto.UpdateReinstatementSettingRequest;
import com.red_escuela.backend.attendance.usecase.reinstatement.GetEnrollmentReinstatementUseCase;
import com.red_escuela.backend.attendance.usecase.reinstatement.GetReinstatementSettingUseCase;
import com.red_escuela.backend.attendance.usecase.reinstatement.ReinstateEnrollmentCommand;
import com.red_escuela.backend.attendance.usecase.reinstatement.ReinstateEnrollmentUseCase;
import com.red_escuela.backend.attendance.usecase.reinstatement.UpdateReinstatementSettingUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReinstatementController {

    private final ReinstateEnrollmentUseCase reinstateEnrollmentUseCase;
    private final GetEnrollmentReinstatementUseCase getEnrollmentReinstatementUseCase;
    private final GetReinstatementSettingUseCase getReinstatementSettingUseCase;
    private final UpdateReinstatementSettingUseCase updateReinstatementSettingUseCase;

    public ReinstatementController(ReinstateEnrollmentUseCase reinstateEnrollmentUseCase,
                                   GetEnrollmentReinstatementUseCase getEnrollmentReinstatementUseCase,
                                   GetReinstatementSettingUseCase getReinstatementSettingUseCase,
                                   UpdateReinstatementSettingUseCase updateReinstatementSettingUseCase) {
        this.reinstateEnrollmentUseCase = reinstateEnrollmentUseCase;
        this.getEnrollmentReinstatementUseCase = getEnrollmentReinstatementUseCase;
        this.getReinstatementSettingUseCase = getReinstatementSettingUseCase;
        this.updateReinstatementSettingUseCase = updateReinstatementSettingUseCase;
    }

    @PostMapping("/program-section-enrollments/{id}/reinstatement")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "attendance.reinstate")
    public ReinstatementResponse reinstate(@PathVariable Long id, @Valid @RequestBody ReinstateEnrollmentRequest request) {
        return reinstateEnrollmentUseCase.reinstateEnrollment(new ReinstateEnrollmentCommand(id, request.reason()));
    }

    @GetMapping("/program-section-enrollments/{id}/reinstatement")
    @RequiresPermission(code = "attendance.reinstate")
    public ReinstatementResponse getReinstatement(@PathVariable Long id) {
        return getEnrollmentReinstatementUseCase.getEnrollmentReinstatement(id);
    }

    @GetMapping("/attendance/reinstatement-settings")
    @RequiresPermission(code = "attendance.configure_reinstatement")
    public ReinstatementSettingResponse getSetting() {
        return getReinstatementSettingUseCase.getReinstatementSetting();
    }

    @PutMapping("/attendance/reinstatement-settings")
    @RequiresPermission(code = "attendance.configure_reinstatement")
    public ReinstatementSettingResponse updateSetting(@Valid @RequestBody UpdateReinstatementSettingRequest request) {
        return updateReinstatementSettingUseCase.updateReinstatementSetting(request.maxPerStudentAndCycle());
    }
}
