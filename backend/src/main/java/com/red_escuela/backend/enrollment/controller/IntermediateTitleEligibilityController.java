package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.IntermediateTitleEligibilityResponse;
import com.red_escuela.backend.enrollment.usecase.curriculumprogress.ReadIntermediateTitleEligibilityUseCase;
import com.red_escuela.backend.enrollment.usecase.curriculumprogress.ReadOwnIntermediateTitleEligibilityUseCase;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IntermediateTitleEligibilityController {

    private final CurrentStudentService currentStudentService;
    private final ReadIntermediateTitleEligibilityUseCase readIntermediateTitleEligibilityUseCase;
    private final ReadOwnIntermediateTitleEligibilityUseCase readOwnIntermediateTitleEligibilityUseCase;

    public IntermediateTitleEligibilityController(
            CurrentStudentService currentStudentService,
            ReadIntermediateTitleEligibilityUseCase readIntermediateTitleEligibilityUseCase,
            ReadOwnIntermediateTitleEligibilityUseCase readOwnIntermediateTitleEligibilityUseCase) {
        this.currentStudentService = currentStudentService;
        this.readIntermediateTitleEligibilityUseCase = readIntermediateTitleEligibilityUseCase;
        this.readOwnIntermediateTitleEligibilityUseCase = readOwnIntermediateTitleEligibilityUseCase;
    }

    @GetMapping("/program-enrollments/{id}/intermediate-titles")
    @RequiresPermission(code = "enrollment.read_program_enrollments")
    public IntermediateTitleEligibilityResponse get(@PathVariable Long id) {
        return readIntermediateTitleEligibilityUseCase.readIntermediateTitleEligibility(id);
    }

    @GetMapping("/me/program-enrollments/{id}/intermediate-titles")
    public IntermediateTitleEligibilityResponse getOwn(@PathVariable Long id) {
        return readOwnIntermediateTitleEligibilityUseCase.readOwnIntermediateTitleEligibility(
                currentStudentService.resolveCurrentStudent().getId(), id);
    }
}
