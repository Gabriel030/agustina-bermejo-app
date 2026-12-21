package com.red_escuela.backend.crm.collection.controller;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseFilter;
import com.red_escuela.backend.crm.collection.domain.CollectionCaseSort;
import com.red_escuela.backend.crm.collection.domain.CollectionPromiseState;
import com.red_escuela.backend.crm.collection.domain.LastContactBucket;
import com.red_escuela.backend.crm.collection.domain.NextTaskBucket;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseFacetsResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseRowResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionContactResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.crm.collection.dto.CreateCollectionTaskRequest;
import com.red_escuela.backend.crm.collection.dto.PaymentPromiseResponse;
import com.red_escuela.backend.crm.collection.dto.ReassignCollectionCaseRequest;
import com.red_escuela.backend.crm.collection.dto.RegisterCollectionContactRequest;
import com.red_escuela.backend.crm.collection.usecase.CompleteCollectionTaskUseCase;
import com.red_escuela.backend.crm.collection.usecase.CreateCollectionTaskUseCase;
import com.red_escuela.backend.crm.collection.usecase.GetCollectionCaseFacetsUseCase;
import com.red_escuela.backend.crm.collection.usecase.GetCollectionCaseUseCase;
import com.red_escuela.backend.crm.collection.usecase.ListCollectionCasesUseCase;
import com.red_escuela.backend.crm.collection.usecase.ListCollectionContactsUseCase;
import com.red_escuela.backend.crm.collection.usecase.ListCollectionTasksUseCase;
import com.red_escuela.backend.crm.collection.usecase.ListPaymentPromisesUseCase;
import com.red_escuela.backend.crm.collection.usecase.ReassignCollectionCaseUseCase;
import com.red_escuela.backend.crm.collection.usecase.RegisterCollectionContactUseCase;
import com.red_escuela.backend.crm.collection.usecase.TakeCollectionCaseUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

@RestController
@RequiresModule(RequiresModule.CRM_COLLECTION)
@RequestMapping("/collection-cases")
public class CollectionCaseController {

    private final ListCollectionCasesUseCase listUseCase;
    private final GetCollectionCaseFacetsUseCase facetsUseCase;
    private final GetCollectionCaseUseCase getUseCase;
    private final TakeCollectionCaseUseCase takeUseCase;
    private final ReassignCollectionCaseUseCase reassignUseCase;
    private final ListCollectionContactsUseCase listContactsUseCase;
    private final RegisterCollectionContactUseCase registerContactUseCase;
    private final ListPaymentPromisesUseCase listPromisesUseCase;
    private final ListCollectionTasksUseCase listTasksUseCase;
    private final CreateCollectionTaskUseCase createTaskUseCase;
    private final CompleteCollectionTaskUseCase completeTaskUseCase;

    public CollectionCaseController(ListCollectionCasesUseCase listUseCase, GetCollectionCaseFacetsUseCase facetsUseCase,
                                    GetCollectionCaseUseCase getUseCase, TakeCollectionCaseUseCase takeUseCase,
                                    ReassignCollectionCaseUseCase reassignUseCase, ListCollectionContactsUseCase listContactsUseCase,
                                    RegisterCollectionContactUseCase registerContactUseCase,
                                    ListPaymentPromisesUseCase listPromisesUseCase, ListCollectionTasksUseCase listTasksUseCase,
                                    CreateCollectionTaskUseCase createTaskUseCase, CompleteCollectionTaskUseCase completeTaskUseCase) {
        this.listUseCase = listUseCase;
        this.facetsUseCase = facetsUseCase;
        this.getUseCase = getUseCase;
        this.takeUseCase = takeUseCase;
        this.reassignUseCase = reassignUseCase;
        this.listContactsUseCase = listContactsUseCase;
        this.registerContactUseCase = registerContactUseCase;
        this.listPromisesUseCase = listPromisesUseCase;
        this.listTasksUseCase = listTasksUseCase;
        this.createTaskUseCase = createTaskUseCase;
        this.completeTaskUseCase = completeTaskUseCase;
    }

    @GetMapping
    @RequiresPermission(code = "billing.read_overdue_contacts")
    public PageResponse<CollectionCaseRowResponse> listCollectionCases(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) List<CollectionPromiseState> promises,
            @RequestParam(required = false) List<Long> assigneeIds,
            @RequestParam(required = false) Boolean unassigned,
            @RequestParam(required = false) List<LastContactBucket> lastContact,
            @RequestParam(required = false) List<NextTaskBucket> nextTask,
            @RequestParam(required = false) Integer daysFrom,
            @RequestParam(required = false) Integer daysTo,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return listUseCase.listCollectionCases(CollectionCaseFilter.of(q, promises, assigneeIds, unassigned, lastContact, nextTask,
                daysFrom, daysTo), CollectionCaseSort.parse(sort), page, size);
    }

    @GetMapping("/facets")
    @RequiresPermission(code = "billing.read_overdue_contacts")
    public CollectionCaseFacetsResponse getCollectionCaseFacets(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) List<CollectionPromiseState> promises,
            @RequestParam(required = false) List<Long> assigneeIds,
            @RequestParam(required = false) Boolean unassigned,
            @RequestParam(required = false) List<LastContactBucket> lastContact,
            @RequestParam(required = false) List<NextTaskBucket> nextTask,
            @RequestParam(required = false) Integer daysFrom,
            @RequestParam(required = false) Integer daysTo) {
        return facetsUseCase.getCollectionCaseFacets(CollectionCaseFilter.of(q, promises, assigneeIds, unassigned, lastContact,
                nextTask, daysFrom, daysTo));
    }

    @GetMapping("/{studentId}")
    @RequiresPermission(code = "crm.read_collection")
    public CollectionCaseResponse getCollectionCase(@PathVariable Long studentId) {
        return getUseCase.getCollectionCase(studentId);
    }

    @PostMapping("/{studentId}/take")
    @RequiresPermission(code = "crm.manage_collection")
    public CollectionCaseResponse takeCollectionCase(@PathVariable Long studentId) {
        return takeUseCase.takeCollectionCase(studentId);
    }

    @PutMapping("/{studentId}/assignee")
    @RequiresPermission(code = "crm.reassign_collection")
    public CollectionCaseResponse reassignCollectionCase(@PathVariable Long studentId,
                                                         @Valid @RequestBody ReassignCollectionCaseRequest request) {
        return reassignUseCase.reassignCollectionCase(studentId, request.assigneePersonId(), request.version());
    }

    @GetMapping("/{studentId}/contacts")
    @RequiresPermission(code = "crm.read_collection")
    public PageResponse<CollectionContactResponse> listCollectionContacts(@PathVariable Long studentId,
                                                                          @RequestParam(defaultValue = "0") int page,
                                                                          @RequestParam(defaultValue = "25") int size) {
        return listContactsUseCase.listCollectionContacts(studentId, page, size);
    }

    @PostMapping("/{studentId}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "crm.manage_collection")
    public CollectionContactResponse registerCollectionContact(@PathVariable Long studentId,
                                                               @Valid @RequestBody RegisterCollectionContactRequest request) {
        return registerContactUseCase.registerCollectionContact(studentId, request);
    }

    @GetMapping("/{studentId}/promises")
    @RequiresPermission(code = "crm.read_collection")
    public PageResponse<PaymentPromiseResponse> listPaymentPromises(@PathVariable Long studentId,
                                                                    @RequestParam(defaultValue = "0") int page,
                                                                    @RequestParam(defaultValue = "25") int size) {
        return listPromisesUseCase.listPaymentPromises(studentId, page, size);
    }

    @GetMapping("/{studentId}/tasks")
    @RequiresPermission(code = "crm.read_collection")
    public PageResponse<CollectionTaskResponse> listCollectionTasks(@PathVariable Long studentId,
                                                                    @RequestParam(defaultValue = "0") int page,
                                                                    @RequestParam(defaultValue = "25") int size) {
        return listTasksUseCase.listCollectionTasks(studentId, page, size);
    }

    @PostMapping("/{studentId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "crm.manage_collection")
    public CollectionTaskResponse createCollectionTask(@PathVariable Long studentId,
                                                       @Valid @RequestBody CreateCollectionTaskRequest request) {
        return createTaskUseCase.createCollectionTask(studentId, request);
    }

    @PostMapping("/{studentId}/tasks/{taskId}/complete")
    @RequiresPermission(code = "crm.manage_collection")
    public CollectionTaskResponse completeCollectionTask(@PathVariable Long studentId, @PathVariable Long taskId) {
        return completeTaskUseCase.completeCollectionTask(studentId, taskId);
    }
}
