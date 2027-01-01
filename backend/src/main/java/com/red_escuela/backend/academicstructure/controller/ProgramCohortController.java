package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.CohortReadinessResponse;
import com.red_escuela.backend.academicstructure.dto.ProgramCohortCatalogResponse;
import com.red_escuela.backend.academicstructure.usecase.cohort.ListProgramCohortsForProgramUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import com.red_escuela.backend.academicstructure.dto.CohortResponsiblePreceptorResponse;
import com.red_escuela.backend.academicstructure.dto.CreateProgramTermCohortRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCohortResponsiblesRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramCohortRequest;
import com.red_escuela.backend.academicstructure.usecase.cohort.DeactivateProgramCohortUseCase;
import com.red_escuela.backend.academicstructure.usecase.cohort.ReactivateProgramCohortUseCase;
import com.red_escuela.backend.academicstructure.usecase.cohort.UpdateProgramCohortUseCase;
import com.red_escuela.backend.academicstructure.usecase.cohort.ReplaceCohortResponsiblesUseCase;
import com.red_escuela.backend.academicstructure.dto.ProgramTermCohortResponse;
import com.red_escuela.backend.academicstructure.usecase.cohort.CreateProgramTermCohortUseCase;
import com.red_escuela.backend.academicstructure.usecase.cohort.GetProgramCohortReadinessUseCase;
import com.red_escuela.backend.academicstructure.usecase.cohort.OpenProgramCohortUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProgramCohortController {

    private final CreateProgramTermCohortUseCase createProgramTermCohortUseCase;
    private final OpenProgramCohortUseCase openProgramCohortUseCase;
    private final GetProgramCohortReadinessUseCase getProgramCohortReadinessUseCase;
    private final ReplaceCohortResponsiblesUseCase replaceCohortResponsiblesUseCase;
    private final UpdateProgramCohortUseCase updateProgramCohortUseCase;
    private final DeactivateProgramCohortUseCase deactivateProgramCohortUseCase;
    private final ReactivateProgramCohortUseCase reactivateProgramCohortUseCase;

    private final ListProgramCohortsForProgramUseCase listProgramCohortsForProgramUseCase;

    public ProgramCohortController(CreateProgramTermCohortUseCase createProgramTermCohortUseCase, OpenProgramCohortUseCase openProgramCohortUseCase,
                                   GetProgramCohortReadinessUseCase getProgramCohortReadinessUseCase,
                                   ReplaceCohortResponsiblesUseCase replaceCohortResponsiblesUseCase,
                                   UpdateProgramCohortUseCase updateProgramCohortUseCase,
                                   DeactivateProgramCohortUseCase deactivateProgramCohortUseCase,
                                   ReactivateProgramCohortUseCase reactivateProgramCohortUseCase,
                                   ListProgramCohortsForProgramUseCase listProgramCohortsForProgramUseCase) {
        this.listProgramCohortsForProgramUseCase = listProgramCohortsForProgramUseCase;
        this.deactivateProgramCohortUseCase = deactivateProgramCohortUseCase;
        this.reactivateProgramCohortUseCase = reactivateProgramCohortUseCase;
        this.updateProgramCohortUseCase = updateProgramCohortUseCase;
        this.replaceCohortResponsiblesUseCase = replaceCohortResponsiblesUseCase;
        this.createProgramTermCohortUseCase = createProgramTermCohortUseCase;
        this.openProgramCohortUseCase = openProgramCohortUseCase;
        this.getProgramCohortReadinessUseCase = getProgramCohortReadinessUseCase;
    }

    @GetMapping("/programs/{id}/cohorts")
    @PreAuthorize("isAuthenticated()")
    public List<ProgramCohortCatalogResponse> listProgramCohorts(@PathVariable Long id) {
        return listProgramCohortsForProgramUseCase.list(id);
    }

    @PostMapping("/programs/{programId}/terms/{termId}/cohorts")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.manage_program_cohorts")
    public ProgramTermCohortResponse createProgramTermCohort(@PathVariable Long programId, @PathVariable Long termId,
                                                             @Valid @RequestBody CreateProgramTermCohortRequest request) {
        return createProgramTermCohortUseCase.createProgramTermCohort(programId, termId, request);
    }

    @GetMapping("/cohorts/{id}/readiness")
    @RequiresPermission(code = "academicstructure.manage_program_cohorts")
    public CohortReadinessResponse getProgramCohortReadiness(@PathVariable Long id) {
        return getProgramCohortReadinessUseCase.getProgramCohortReadiness(id);
    }

    @PutMapping("/cohorts/{id}")
    @RequiresPermission(code = "academicstructure.manage_program_cohorts")
    public ProgramTermCohortResponse updateProgramCohort(@PathVariable Long id, @Valid @RequestBody UpdateProgramCohortRequest request) {
        return updateProgramCohortUseCase.update(id, request);
    }

    @PostMapping("/cohorts/{id}/open")
    @RequiresPermission(code = "academicstructure.manage_program_cohorts")
    public ProgramTermCohortResponse openProgramCohort(@PathVariable Long id) {
        return openProgramCohortUseCase.openProgramCohort(id);
    }

    @PostMapping("/cohorts/{id}/deactivate")
    @RequiresPermission(code = "academicstructure.manage_program_cohorts")
    public ProgramTermCohortResponse deactivateProgramCohort(@PathVariable Long id) {
        return deactivateProgramCohortUseCase.deactivate(id);
    }

    @PostMapping("/cohorts/{id}/reactivate")
    @RequiresPermission(code = "academicstructure.manage_program_cohorts")
    public ProgramTermCohortResponse reactivateProgramCohort(@PathVariable Long id) {
        return reactivateProgramCohortUseCase.reactivate(id);
    }

    @PutMapping("/cohorts/{id}/responsible-preceptors")
    @RequiresPermission(code = "academicstructure.manage_preceptor_assignments")
    public List<CohortResponsiblePreceptorResponse> replaceResponsiblePreceptors(@PathVariable Long id,
                                                                                @Valid @RequestBody UpdateCohortResponsiblesRequest request) {
        return replaceCohortResponsiblesUseCase.replace(id, request.responsiblePreceptorIds());
    }
}
