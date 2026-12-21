package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.enrollment.dto.ClaimProspectRequest;
import com.red_escuela.backend.enrollment.dto.CreateProspectTaskRequest;
import com.red_escuela.backend.enrollment.dto.MyProspectTaskFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskGridFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskSort;
import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectTaskFacetsResponse;
import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.dto.RegisterProspectContactRequest;
import com.red_escuela.backend.enrollment.usecase.prospect.ClaimProspectCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ClaimProspectUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.CompleteProspectTaskUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.CreateProspectTaskCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.CreateProspectTaskUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.GetMyProspectTaskFacetsUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ListMyProspectTasksCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ListMyProspectTasksUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectActivityCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectContactsUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.ListProspectTasksUseCase;
import com.red_escuela.backend.enrollment.usecase.prospect.RegisterProspectContactCommand;
import com.red_escuela.backend.enrollment.usecase.prospect.RegisterProspectContactUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RequiresModule(RequiresModule.CRM)
@RestController
public class ProspectActivityController {

    private final RegisterProspectContactUseCase registerProspectContact;
    private final ListProspectContactsUseCase listProspectContacts;
    private final CreateProspectTaskUseCase createProspectTask;
    private final ListProspectTasksUseCase listProspectTasks;
    private final CompleteProspectTaskUseCase completeProspectTask;
    private final ListMyProspectTasksUseCase listMyProspectTasks;
    private final ClaimProspectUseCase claimProspect;
    private final GetMyProspectTaskFacetsUseCase getMyProspectTaskFacets;

    public ProspectActivityController(RegisterProspectContactUseCase registerProspectContact,
                                      ListProspectContactsUseCase listProspectContacts,
                                      CreateProspectTaskUseCase createProspectTask, ListProspectTasksUseCase listProspectTasks,
                                      CompleteProspectTaskUseCase completeProspectTask,
                                      ListMyProspectTasksUseCase listMyProspectTasks, ClaimProspectUseCase claimProspect,
                                      GetMyProspectTaskFacetsUseCase getMyProspectTaskFacets) {
        this.registerProspectContact = registerProspectContact;
        this.listProspectContacts = listProspectContacts;
        this.createProspectTask = createProspectTask;
        this.listProspectTasks = listProspectTasks;
        this.completeProspectTask = completeProspectTask;
        this.listMyProspectTasks = listMyProspectTasks;
        this.claimProspect = claimProspect;
        this.getMyProspectTaskFacets = getMyProspectTaskFacets;
    }

    @GetMapping("/prospects/{id}/contacts")
    @RequiresPermission(code = "enrollment.read_prospects")
    public PageResponse<ProspectContactResponse> listContacts(@PathVariable Long id,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "25") int size) {
        return listProspectContacts.list(new ListProspectActivityCommand(id, page, size));
    }

    @PostMapping("/prospects/{id}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectContactResponse registerContact(@PathVariable Long id,
                                                   @Valid @RequestBody RegisterProspectContactRequest request) {
        return registerProspectContact.register(new RegisterProspectContactCommand(id, request));
    }

    @GetMapping("/prospects/{id}/tasks")
    @RequiresPermission(code = "enrollment.read_prospects")
    public PageResponse<ProspectTaskResponse> listTasks(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "25") int size) {
        return listProspectTasks.list(new ListProspectActivityCommand(id, page, size));
    }

    @PostMapping("/prospects/{id}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectTaskResponse createTask(@PathVariable Long id, @Valid @RequestBody CreateProspectTaskRequest request) {
        return createProspectTask.create(new CreateProspectTaskCommand(id, request));
    }

    @PostMapping("/prospects/{id}/follow-up/claim")
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectFollowUpResponse claim(@PathVariable Long id, @Valid @RequestBody ClaimProspectRequest request) {
        return claimProspect.claim(new ClaimProspectCommand(id, request.version()));
    }

    @PostMapping("/prospect-tasks/{taskId}/completion")
    @RequiresPermission(code = "enrollment.manage_prospects")
    public ProspectTaskResponse completeTask(@PathVariable Long taskId) {
        return completeProspectTask.complete(taskId);
    }

    @GetMapping("/prospect-tasks/mine")
    @RequiresPermission(code = "enrollment.read_prospects")
    public PageResponse<ProspectTaskResponse> listMyTasks(@RequestParam(required = false) MyProspectTaskFilter filter,
                                                          @RequestParam(required = false) List<MyProspectTaskFilter> due,
                                                          @RequestParam(required = false) String search,
                                                          @RequestParam(required = false) String description,
                                                          @RequestParam(required = false) String prospectName,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
                                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
                                                          @RequestParam(required = false) String sort,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "25") int size) {
        return listMyProspectTasks.list(new ListMyProspectTasksCommand(MyTaskGridFilter.of(search, description, prospectName,
                filter, due, dueFrom, dueTo), MyTaskSort.parse(sort), page, size));
    }

    @GetMapping("/prospect-tasks/mine/facets")
    @RequiresPermission(code = "enrollment.read_prospects")
    public ProspectTaskFacetsResponse getMyTaskFacets(@RequestParam(required = false) MyProspectTaskFilter filter,
                                                      @RequestParam(required = false) List<MyProspectTaskFilter> due,
                                                      @RequestParam(required = false) String search,
                                                      @RequestParam(required = false) String description,
                                                      @RequestParam(required = false) String prospectName,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo) {
        return getMyProspectTaskFacets.getMyTaskFacets(MyTaskGridFilter.of(search, description, prospectName, filter, due,
                dueFrom, dueTo));
    }
}
