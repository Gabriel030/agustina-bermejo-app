package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.domain.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.dto.ListUncoveredPreceptorTargetsCommand;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageRequest;
import com.red_escuela.backend.identity.dto.ReassignPreceptorCoverageResponse;
import com.red_escuela.backend.identity.dto.UncoveredPreceptorTargetResponse;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.usecase.preceptorcoverage.ListUncoveredPreceptorTargetsUseCase;
import com.red_escuela.backend.identity.usecase.preceptorcoverage.ReassignPreceptorCoverageUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/preceptor-coverage")
public class PreceptorCoverageController {

    private static final String PERMISSION = "academicstructure.manage_preceptor_coverage";
    private static final String LEGACY_ROLES = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR";

    private final ListUncoveredPreceptorTargetsUseCase listUncoveredPreceptorTargetsUseCase;
    private final ReassignPreceptorCoverageUseCase reassignPreceptorCoverageUseCase;
    private final CurrentActorFinder currentActorFinder;

    public PreceptorCoverageController(ListUncoveredPreceptorTargetsUseCase listUncoveredPreceptorTargetsUseCase,
                                       ReassignPreceptorCoverageUseCase reassignPreceptorCoverageUseCase,
                                       CurrentActorFinder currentActorFinder) {
        this.listUncoveredPreceptorTargetsUseCase = listUncoveredPreceptorTargetsUseCase;
        this.reassignPreceptorCoverageUseCase = reassignPreceptorCoverageUseCase;
        this.currentActorFinder = currentActorFinder;
    }

    @GetMapping("/uncovered")
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public PageResponse<UncoveredPreceptorTargetResponse> listUncovered(
            @RequestParam(required = false) PreceptorTargetKind kind,
            @RequestParam(required = false) PreceptorCoverageStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return listUncoveredPreceptorTargetsUseCase.listUncoveredPreceptorTargets(new ListUncoveredPreceptorTargetsCommand(
                kind, status == null ? PreceptorCoverageStatus.WITHOUT_ACTIVE_PRECEPTOR : status, search, page, size));
    }

    @PostMapping("/reassign")
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public ReassignPreceptorCoverageResponse reassign(@Valid @RequestBody ReassignPreceptorCoverageRequest request) {
        return reassignPreceptorCoverageUseCase.reassignPreceptorCoverage(new ReassignPreceptorCoverageCommand(
                request.preceptorId(), request.targets(), currentActorFinder.currentPersonId()));
    }
}
