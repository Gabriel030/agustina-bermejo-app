package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.enrollment.dto.ChangeProspectFollowUpRequest;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectListFilter;
import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.dto.ProspectResponse;
import com.red_escuela.backend.enrollment.usecase.prospect.ChangeProspectFollowUpCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ChangeProspectFollowUpUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.CreateProspectByStaffUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ExportProspectsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ExportProspectsUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectFollowUpUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectsUseCase;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPersonalDataVisibility;
import com.red_escuela.backend.shared.export.ExportedFileResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prospects")
public class ProspectStaffController {

    private final CreateProspectByStaffUseCase createProspectByStaff;
    private final ListProspectsUseCase listProspects;
    private final GetProspectFollowUpUseCase getProspectFollowUp;
    private final ChangeProspectFollowUpUseCase changeProspectFollowUp;
    private final ExportProspectsUseCase exportProspects;
    private final ExportPersonalDataVisibility exportPersonalDataVisibility;

    public ProspectStaffController(CreateProspectByStaffUseCase createProspectByStaff, ListProspectsUseCase listProspects,
                                   GetProspectFollowUpUseCase getProspectFollowUp,
                                   ChangeProspectFollowUpUseCase changeProspectFollowUp,
                                   ExportProspectsUseCase exportProspects, ExportPersonalDataVisibility exportPersonalDataVisibility) {
        this.createProspectByStaff = createProspectByStaff;
        this.listProspects = listProspects;
        this.getProspectFollowUp = getProspectFollowUp;
        this.changeProspectFollowUp = changeProspectFollowUp;
        this.exportProspects = exportProspects;
        this.exportPersonalDataVisibility = exportPersonalDataVisibility;
    }

    @PostMapping("/by-staff")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectResponse createProspectByStaff(@Valid @RequestBody CreateProspectRequest request) {
        return createProspectByStaff.create(request);
    }

    @GetMapping
    @RequiresPermission(code = "enrollment.read_prospects")
    public PageResponse<ProspectListItemResponse> listProspects(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ProspectStage stage,
            @RequestParam(required = false) ProspectSource source,
            @RequestParam(required = false) Long assignedPersonId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return listProspects.list(new ListProspectsCommand(search, new ProspectListFilter(stage, source, assignedPersonId),
                page, size));
    }

    @GetMapping("/{id}/follow-up")
    @RequiresPermission(code = "enrollment.read_prospects")
    public ProspectFollowUpResponse getFollowUp(@PathVariable Long id) {
        return getProspectFollowUp.getProspectFollowUp(id);
    }

    @PutMapping("/{id}/follow-up")
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectFollowUpResponse changeFollowUp(@PathVariable Long id,
                                                   @Valid @RequestBody ChangeProspectFollowUpRequest request) {
        return changeProspectFollowUp.changeProspectFollowUp(new ChangeProspectFollowUpCommand(id, request));
    }

    @GetMapping("/export")
    @PreAuthorize("@permissionGate.allows(authentication, 'enrollment.read_prospects') and @permissionGate.allows(authentication, 'enrollment.export_prospects')")
    public ResponseEntity<byte[]> exportProspects(@RequestParam(required = false) String search, @RequestParam String format) {
        return ExportedFileResponse.of(exportProspects.exportProspects(new ExportProspectsCommand(search,
                ExportFormat.parse(format), exportPersonalDataVisibility.currentActorSeesPersonalData())));
    }
}
