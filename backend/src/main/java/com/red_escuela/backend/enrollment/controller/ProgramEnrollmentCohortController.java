package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentCohortSuggestionResponse;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;
import com.red_escuela.backend.enrollment.usecase.programenrollment.CompleteProgramEnrollmentCohortUseCase;
import com.red_escuela.backend.enrollment.usecase.programenrollment.SuggestProgramEnrollmentCohortUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProgramEnrollmentCohortController {
    private final SuggestProgramEnrollmentCohortUseCase suggestCohort;
    private final CompleteProgramEnrollmentCohortUseCase completeCohort;

    public ProgramEnrollmentCohortController(SuggestProgramEnrollmentCohortUseCase suggestCohort,
                                             CompleteProgramEnrollmentCohortUseCase completeCohort) {
        this.suggestCohort = suggestCohort;
        this.completeCohort = completeCohort;
    }

    @GetMapping("/program-enrollments/{id}/cohort-suggestion")
    @RequiresPermission(code = "enrollment.complete_program_enrollment_cohort")
    public ProgramEnrollmentCohortSuggestionResponse suggest(@PathVariable Long id) {
        return suggestCohort.suggest(id);
    }

    @PostMapping("/program-enrollments/{id}/cohort")
    @RequiresPermission(code = "enrollment.complete_program_enrollment_cohort")
    public ProgramEnrollmentResponse complete(@PathVariable Long id) {
        return completeCohort.complete(id);
    }
}
