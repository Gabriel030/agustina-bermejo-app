package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.enrollment.dto.AssignableProspectStaffResponse;
import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.enrollment.dto.ChangeProspectFollowUpRequest;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectFacetsResponse;
import com.red_escuela.backend.enrollment.dto.ProspectDocumentationBucket;
import com.red_escuela.backend.enrollment.dto.ProspectGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectLastContactBucket;
import com.red_escuela.backend.enrollment.dto.ProspectNextTaskBucket;
import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.dto.ProspectResponse;
import com.red_escuela.backend.enrollment.dto.ProspectSort;
import com.red_escuela.backend.enrollment.usecase.prospect.ChangeProspectFollowUpCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ChangeProspectFollowUpUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.CreateProspectByStaffUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ExportProspectsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ExportProspectsUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectFacetsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectFacetsUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.GetProspectFollowUpUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ListAssignableProspectStaffUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectsCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectsUseCase;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPersonalDataVisibility;
import com.red_escuela.backend.shared.export.ExportedFileResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
    private final GetProspectFacetsUseCase getProspectFacets;
    private final ChangeProspectFollowUpUseCase changeProspectFollowUp;
    private final ExportProspectsUseCase exportProspects;
    private final ExportPersonalDataVisibility exportPersonalDataVisibility;
    private final ListAssignableProspectStaffUseCase listAssignableProspectStaff;

    public ProspectStaffController(CreateProspectByStaffUseCase createProspectByStaff, ListProspectsUseCase listProspects,
                                   GetProspectFollowUpUseCase getProspectFollowUp, GetProspectFacetsUseCase getProspectFacets,
                                   ChangeProspectFollowUpUseCase changeProspectFollowUp,
                                   ExportProspectsUseCase exportProspects, ExportPersonalDataVisibility exportPersonalDataVisibility,
                                   ListAssignableProspectStaffUseCase listAssignableProspectStaff) {
        this.createProspectByStaff = createProspectByStaff;
        this.listProspects = listProspects;
        this.getProspectFollowUp = getProspectFollowUp;
        this.getProspectFacets = getProspectFacets;
        this.changeProspectFollowUp = changeProspectFollowUp;
        this.exportProspects = exportProspects;
        this.exportPersonalDataVisibility = exportPersonalDataVisibility;
        this.listAssignableProspectStaff = listAssignableProspectStaff;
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
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) ProspectStage stage,
            @RequestParam(required = false) List<ProspectStage> stages,
            @RequestParam(required = false) ProspectSource source,
            @RequestParam(required = false) List<ProspectSource> sources,
            @RequestParam(required = false) Boolean withoutSource,
            @RequestParam(required = false) Long assignedPersonId,
            @RequestParam(required = false) List<Long> assignedPersonIds,
            @RequestParam(required = false) Boolean unassigned,
            @RequestParam(required = false) List<ProspectLastContactBucket> lastContact,
            @RequestParam(required = false) List<ProspectNextTaskBucket> nextTask,
            @RequestParam(required = false) List<ProspectDocumentationBucket> documentation,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate registeredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate registeredTo,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return listProspects.list(new ListProspectsCommand(ProspectGridFilter.of(search, name, email, stage, stages, source,
                sources, withoutSource, assignedPersonId, assignedPersonIds, unassigned, lastContact, registeredFrom,
                registeredTo, nextTask, documentation), ProspectSort.parse(sort), page, size));
    }

    @RequiresModule(RequiresModule.CRM)
    @GetMapping("/assignable-staff")
    @RequiresPermission(code = "enrollment.read_prospects")
    public List<AssignableProspectStaffResponse> listAssignableStaff() {
        return listAssignableProspectStaff.listAssignableProspectStaff();
    }

    @RequiresModule(RequiresModule.CRM)
    @GetMapping("/facets")
    @RequiresPermission(code = "enrollment.read_prospects")
    public ProspectFacetsResponse getFacets(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) ProspectStage stage,
            @RequestParam(required = false) List<ProspectStage> stages,
            @RequestParam(required = false) ProspectSource source,
            @RequestParam(required = false) List<ProspectSource> sources,
            @RequestParam(required = false) Boolean withoutSource,
            @RequestParam(required = false) Long assignedPersonId,
            @RequestParam(required = false) List<Long> assignedPersonIds,
            @RequestParam(required = false) Boolean unassigned,
            @RequestParam(required = false) List<ProspectLastContactBucket> lastContact,
            @RequestParam(required = false) List<ProspectNextTaskBucket> nextTask,
            @RequestParam(required = false) List<ProspectDocumentationBucket> documentation,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate registeredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate registeredTo,
            @RequestParam(required = false) String assigneeQuery,
            @RequestParam(required = false) Integer limit) {
        return getProspectFacets.getProspectFacets(new GetProspectFacetsCommand(ProspectGridFilter.of(search, name, email,
                stage, stages, source, sources, withoutSource, assignedPersonId, assignedPersonIds, unassigned, lastContact,
                registeredFrom, registeredTo, nextTask, documentation), assigneeQuery, limit));
    }

    @RequiresModule(RequiresModule.CRM)
    @GetMapping("/{id}/follow-up")
    @RequiresPermission(code = "enrollment.read_prospects")
    public ProspectFollowUpResponse getFollowUp(@PathVariable Long id) {
        return getProspectFollowUp.getProspectFollowUp(id);
    }

    @RequiresModule(RequiresModule.CRM)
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
