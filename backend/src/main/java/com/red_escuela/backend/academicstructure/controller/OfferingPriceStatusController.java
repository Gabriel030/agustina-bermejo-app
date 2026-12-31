package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.OfferingPriceStatusResponse;
import com.red_escuela.backend.academicstructure.dto.PriceApprovalRequirementResponse;
import com.red_escuela.backend.academicstructure.usecase.GetOfferingPriceStatusUseCase;
import com.red_escuela.backend.shared.module.HidesPricesWhenBillingOff;
import com.red_escuela.backend.shared.module.HidesAmountsFromPreceptor;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@HidesAmountsFromPreceptor
@HidesPricesWhenBillingOff
public class OfferingPriceStatusController {

    private final GetOfferingPriceStatusUseCase getPriceStatus;

    public OfferingPriceStatusController(GetOfferingPriceStatusUseCase getPriceStatus) {
        this.getPriceStatus = getPriceStatus;
    }

    @GetMapping("/courses/price-approval")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public PriceApprovalRequirementResponse getCourseRequirement() {
        return new PriceApprovalRequirementResponse(getPriceStatus.requiresApproval());
    }

    @GetMapping("/programs/price-approval")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public PriceApprovalRequirementResponse getProgramRequirement() {
        return new PriceApprovalRequirementResponse(getPriceStatus.requiresApproval());
    }

    @GetMapping("/courses/{id}/price-status")
    @RequiresPermission(code = "academicstructure.manage_courses")
    public OfferingPriceStatusResponse getCourseStatus(@PathVariable Long id) {
        return getPriceStatus.ofCourse(id);
    }

    @GetMapping("/programs/{id}/price-status")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public OfferingPriceStatusResponse getProgramStatus(@PathVariable Long id) {
        return getPriceStatus.ofProgram(id);
    }
}
