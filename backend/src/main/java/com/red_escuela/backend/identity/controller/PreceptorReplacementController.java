package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import com.red_escuela.backend.identity.dto.CreatePreceptorCoverageCommand;
import com.red_escuela.backend.identity.dto.CreatePreceptorCoverageRequest;
import com.red_escuela.backend.identity.dto.ListPreceptorCoveragesCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResponse;
import com.red_escuela.backend.identity.dto.PreceptorHolderAssignmentsResponse;
import com.red_escuela.backend.identity.usecase.preceptorreplacement.ListPreceptorHolderAssignmentsUseCase;
import com.red_escuela.backend.identity.usecase.preceptorreplacement.CancelPreceptorCoverageUseCase;
import com.red_escuela.backend.identity.usecase.preceptorreplacement.CreatePreceptorCoverageUseCase;
import com.red_escuela.backend.identity.usecase.preceptorreplacement.EndPreceptorCoverageUseCase;
import com.red_escuela.backend.identity.usecase.preceptorreplacement.ListPreceptorCoveragesUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/preceptor-coverages")
public class PreceptorReplacementController {

    private static final String PERMISSION = "academicstructure.manage_preceptor_coverage";
    private static final String LEGACY_ROLES = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR";

    private final CreatePreceptorCoverageUseCase createPreceptorCoverageUseCase;
    private final ListPreceptorCoveragesUseCase listPreceptorCoveragesUseCase;
    private final EndPreceptorCoverageUseCase endPreceptorCoverageUseCase;
    private final CancelPreceptorCoverageUseCase cancelPreceptorCoverageUseCase;
    private final ListPreceptorHolderAssignmentsUseCase listPreceptorHolderAssignmentsUseCase;
    private final CurrentActorFinder currentActorFinder;

    public PreceptorReplacementController(CreatePreceptorCoverageUseCase createPreceptorCoverageUseCase,
                                       ListPreceptorCoveragesUseCase listPreceptorCoveragesUseCase,
                                       EndPreceptorCoverageUseCase endPreceptorCoverageUseCase,
                                       CancelPreceptorCoverageUseCase cancelPreceptorCoverageUseCase,
                                       ListPreceptorHolderAssignmentsUseCase listPreceptorHolderAssignmentsUseCase,
                                       CurrentActorFinder currentActorFinder) {
        this.createPreceptorCoverageUseCase = createPreceptorCoverageUseCase;
        this.listPreceptorCoveragesUseCase = listPreceptorCoveragesUseCase;
        this.endPreceptorCoverageUseCase = endPreceptorCoverageUseCase;
        this.cancelPreceptorCoverageUseCase = cancelPreceptorCoverageUseCase;
        this.listPreceptorHolderAssignmentsUseCase = listPreceptorHolderAssignmentsUseCase;
        this.currentActorFinder = currentActorFinder;
    }

    @GetMapping
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public List<PreceptorCoverageResponse> list(@RequestParam(required = false) PreceptorCoveragePhase phase,
                                                @RequestParam(required = false) Long holderPersonId,
                                                @RequestParam(required = false) Long replacementPersonId) {
        return listPreceptorCoveragesUseCase
                .listPreceptorCoverages(new ListPreceptorCoveragesCommand(phase, holderPersonId, replacementPersonId))
                .stream().map(PreceptorCoverageResponse::from).toList();
    }

    @GetMapping("/holder-assignments")
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public PreceptorHolderAssignmentsResponse listHolderAssignments(@RequestParam Long holderPersonId) {
        return listPreceptorHolderAssignmentsUseCase.listPreceptorHolderAssignments(holderPersonId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public PreceptorCoverageResponse create(@Valid @RequestBody CreatePreceptorCoverageRequest request) {
        return PreceptorCoverageResponse.from(createPreceptorCoverageUseCase.createPreceptorCoverage(
                new CreatePreceptorCoverageCommand(request.holderPersonId(), request.replacementPersonId(), request.startsOn(),
                        request.endsOn(), request.subjectSectionIds(), request.courseSectionIds(), request.programCohortIds(),
                        currentActorFinder.currentPersonId())));
    }

    @PostMapping("/{id}/end")
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public PreceptorCoverageResponse end(@PathVariable Long id) {
        return PreceptorCoverageResponse.from(
                endPreceptorCoverageUseCase.endPreceptorCoverage(id, currentActorFinder.currentPersonId()));
    }

    @PostMapping("/{id}/cancel")
    @RequiresPermissionWithoutInheritance(code = PERMISSION, legacyRoles = LEGACY_ROLES)
    public PreceptorCoverageResponse cancel(@PathVariable Long id) {
        return PreceptorCoverageResponse.from(
                cancelPreceptorCoverageUseCase.cancelPreceptorCoverage(id, currentActorFinder.currentPersonId()));
    }
}
