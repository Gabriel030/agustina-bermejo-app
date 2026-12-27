package com.red_escuela.backend.crm.campaign.controller;

import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.dto.ApplicableCampaignResponse;
import com.red_escuela.backend.crm.campaign.dto.AttributeProspectRequest;
import com.red_escuela.backend.crm.campaign.dto.CampaignAttributionResponse;
import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.dto.CreateCampaignRequest;
import com.red_escuela.backend.crm.campaign.dto.ProgramApplicableCampaignResponse;
import com.red_escuela.backend.crm.campaign.dto.UpdateCampaignRequest;
import com.red_escuela.backend.crm.campaign.usecase.ActivateCampaignUseCase;
import com.red_escuela.backend.crm.campaign.usecase.AttributeProspectToCampaignCommand;
import com.red_escuela.backend.crm.campaign.usecase.AttributeProspectToCampaignUseCase;
import com.red_escuela.backend.crm.campaign.usecase.CreateCampaignCommand;
import com.red_escuela.backend.crm.campaign.usecase.CreateCampaignUseCase;
import com.red_escuela.backend.crm.campaign.usecase.EndCampaignUseCase;
import com.red_escuela.backend.crm.campaign.usecase.FindBestApplicableCampaignCommand;
import com.red_escuela.backend.crm.campaign.usecase.FindBestApplicableCampaignUseCase;
import com.red_escuela.backend.crm.campaign.usecase.FindBestApplicableCampaignsByProgramsUseCase;
import com.red_escuela.backend.crm.campaign.usecase.GetCampaignUseCase;
import com.red_escuela.backend.crm.campaign.usecase.ListCampaignsCommand;
import com.red_escuela.backend.crm.campaign.usecase.ListCampaignsUseCase;
import com.red_escuela.backend.crm.campaign.usecase.UpdateCampaignCommand;
import com.red_escuela.backend.crm.campaign.usecase.UpdateCampaignUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiresModule(RequiresModule.CRM)
@RestController
@RequestMapping("/campaigns")
public class CampaignController {

    private final CreateCampaignUseCase createUseCase;
    private final UpdateCampaignUseCase updateUseCase;
    private final ActivateCampaignUseCase activateUseCase;
    private final EndCampaignUseCase endUseCase;
    private final GetCampaignUseCase getUseCase;
    private final ListCampaignsUseCase listUseCase;
    private final AttributeProspectToCampaignUseCase attributeUseCase;
    private final FindBestApplicableCampaignUseCase findBestApplicableUseCase;
    private final FindBestApplicableCampaignsByProgramsUseCase findBestApplicableByProgramsUseCase;

    public CampaignController(CreateCampaignUseCase createUseCase, UpdateCampaignUseCase updateUseCase,
                              ActivateCampaignUseCase activateUseCase, EndCampaignUseCase endUseCase,
                              GetCampaignUseCase getUseCase, ListCampaignsUseCase listUseCase,
                              AttributeProspectToCampaignUseCase attributeUseCase,
                              FindBestApplicableCampaignUseCase findBestApplicableUseCase,
                              FindBestApplicableCampaignsByProgramsUseCase findBestApplicableByProgramsUseCase) {
        this.createUseCase = createUseCase;
        this.updateUseCase = updateUseCase;
        this.activateUseCase = activateUseCase;
        this.endUseCase = endUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
        this.attributeUseCase = attributeUseCase;
        this.findBestApplicableUseCase = findBestApplicableUseCase;
        this.findBestApplicableByProgramsUseCase = findBestApplicableByProgramsUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "crm.manage_campaign")
    public CampaignResponse createCampaign(@Valid @RequestBody CreateCampaignRequest request) {
        return createUseCase.createCampaign(new CreateCampaignCommand(request.toTerms()));
    }

    @PutMapping("/{id}")
    @RequiresPermission(code = "crm.manage_campaign")
    public CampaignResponse updateCampaign(@PathVariable Long id, @Valid @RequestBody UpdateCampaignRequest request) {
        return updateUseCase.updateCampaign(new UpdateCampaignCommand(id, request.toTerms(), request.version()));
    }

    @PostMapping("/{id}/activate")
    @RequiresPermission(code = "crm.manage_campaign")
    public CampaignResponse activateCampaign(@PathVariable Long id) {
        return activateUseCase.activateCampaign(id);
    }

    @PostMapping("/{id}/end")
    @RequiresPermission(code = "crm.manage_campaign")
    public CampaignResponse endCampaign(@PathVariable Long id) {
        return endUseCase.endCampaign(id);
    }

    @PostMapping("/{id}/attributions")
    @RequiresPermission(code = "crm.manage_campaign")
    public CampaignAttributionResponse attributeProspect(@PathVariable Long id, @Valid @RequestBody AttributeProspectRequest request) {
        return attributeUseCase.attributeProspectToCampaign(new AttributeProspectToCampaignCommand(id, request.prospectId(), request.channel()));
    }

    @GetMapping("/applicable")
    @ApiResponse(responseCode = "200", description = "Campaña aplicable de mayor beneficio")
    @ApiResponse(responseCode = "204", description = "No hay campaña aplicable", content = @Content)
    @RequiresPermission(code = "crm.read_campaign")
    public ResponseEntity<ApplicableCampaignResponse> findBestApplicableCampaign(@RequestParam(required = false) Long prospectId,
                                                                                @RequestParam Long programId,
                                                                                @RequestParam(required = false) Long cohortId) {
        return findBestApplicableUseCase.findBestApplicableCampaign(new FindBestApplicableCampaignCommand(prospectId, programId, cohortId))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/applicable/by-programs")
    @RequiresPermission(code = "crm.read_campaign")
    public List<ProgramApplicableCampaignResponse> findBestApplicableCampaignsByPrograms(@RequestParam List<Long> programIds) {
        return findBestApplicableByProgramsUseCase.findBestApplicableCampaignsByPrograms(programIds);
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "crm.read_campaign")
    public CampaignResponse getCampaign(@PathVariable Long id) {
        return getUseCase.getCampaign(id);
    }

    @GetMapping
    @RequiresPermission(code = "crm.read_campaign")
    public PageResponse<CampaignResponse> listCampaigns(@RequestParam(required = false) List<CampaignStatus> statuses,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "25") int size) {
        return listUseCase.listCampaigns(new ListCampaignsCommand(statuses, page, size));
    }
}
