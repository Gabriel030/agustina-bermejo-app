package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.CloseCourseRegistrationRequest;
import com.red_escuela.backend.academicstructure.usecase.cycle.CloseCourseRegistrationUseCase;
import com.red_escuela.backend.shared.permission.OpenToAuthenticated;
import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.CreateAcademicOfferingCycleRequest;
import com.red_escuela.backend.academicstructure.dto.CreateCycleSectionRequest;
import com.red_escuela.backend.academicstructure.dto.CycleConflictsResponse;
import com.red_escuela.backend.academicstructure.dto.CycleSectionResponse;
import com.red_escuela.backend.academicstructure.dto.ModifySectionRequest;
import com.red_escuela.backend.academicstructure.dto.RejectCycleRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateAcademicOfferingCycleRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;
import com.red_escuela.backend.academicstructure.usecase.cycle.ChangeCoursePeriodUseCase;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.usecase.cycle.ApproveCycleUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.ApproveSectionModificationUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.ChangeAcademicOfferingCycleTermUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.CreateAcademicOfferingCycleUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.DeleteAcademicOfferingCycleUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.CreateCycleSectionUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.GetAcademicOfferingCycleUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.GetCycleConflictsUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.GetCycleSectionsUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.ListAcademicOfferingCyclesUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.RejectCycleUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.RejectSectionModificationUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.RequestSectionModificationUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.SubmitCycleForApprovalUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.academicstructure.dto.ReplaceSectionScheduleRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseEditionRequest;
import com.red_escuela.backend.academicstructure.usecase.cycle.ChangeCourseEditionSettingsUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.ReplaceDraftSectionScheduleUseCase;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AcademicOfferingCycleController {

    private final CreateAcademicOfferingCycleUseCase createCycle;
    private final ListAcademicOfferingCyclesUseCase listCycles;
    private final CreateCycleSectionUseCase createSection;
    private final SubmitCycleForApprovalUseCase submitCycle;
    private final ApproveCycleUseCase approveCycle;
    private final RejectCycleUseCase rejectCycle;
    private final GetCycleSectionsUseCase getCycleSections;
    private final RequestSectionModificationUseCase requestModification;
    private final ApproveSectionModificationUseCase approveModification;
    private final RejectSectionModificationUseCase rejectModification;
    private final GetAcademicOfferingCycleUseCase getCycle;
    private final GetCycleConflictsUseCase getCycleConflicts;
    private final ChangeAcademicOfferingCycleTermUseCase changeCycleTerm;
    private final DeleteAcademicOfferingCycleUseCase deleteCycle;

    private final ChangeCoursePeriodUseCase changeCoursePeriod;
    private final ChangeCourseEditionSettingsUseCase changeCourseEditionSettings;
    private final ReplaceDraftSectionScheduleUseCase replaceDraftSectionSchedule;
    private final CloseCourseRegistrationUseCase closeRegistration;

    public AcademicOfferingCycleController(
            CreateAcademicOfferingCycleUseCase createCycle,
            ListAcademicOfferingCyclesUseCase listCycles,
            CreateCycleSectionUseCase createSection,
            SubmitCycleForApprovalUseCase submitCycle,
            ApproveCycleUseCase approveCycle,
            RejectCycleUseCase rejectCycle,
            GetCycleSectionsUseCase getCycleSections,
            RequestSectionModificationUseCase requestModification,
            ApproveSectionModificationUseCase approveModification,
            RejectSectionModificationUseCase rejectModification,
            GetAcademicOfferingCycleUseCase getCycle,
            GetCycleConflictsUseCase getCycleConflicts,
            ChangeAcademicOfferingCycleTermUseCase changeCycleTerm,
            DeleteAcademicOfferingCycleUseCase deleteCycle,
            ChangeCoursePeriodUseCase changeCoursePeriod,
            ChangeCourseEditionSettingsUseCase changeCourseEditionSettings,
            ReplaceDraftSectionScheduleUseCase replaceDraftSectionSchedule,
            CloseCourseRegistrationUseCase closeRegistration
    ) {
        this.createCycle = createCycle;
        this.listCycles = listCycles;
        this.createSection = createSection;
        this.submitCycle = submitCycle;
        this.approveCycle = approveCycle;
        this.rejectCycle = rejectCycle;
        this.getCycleSections = getCycleSections;
        this.requestModification = requestModification;
        this.approveModification = approveModification;
        this.rejectModification = rejectModification;
        this.getCycle = getCycle;
        this.getCycleConflicts = getCycleConflicts;
        this.changeCycleTerm = changeCycleTerm;
        this.deleteCycle = deleteCycle;
        this.changeCoursePeriod = changeCoursePeriod;
        this.changeCourseEditionSettings = changeCourseEditionSettings;
        this.replaceDraftSectionSchedule = replaceDraftSectionSchedule;
        this.closeRegistration = closeRegistration;
    }

    @PostMapping("/academic-offering-cycles")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public AcademicOfferingCycleResponse create(@Valid @RequestBody CreateAcademicOfferingCycleRequest request) {
        return createCycle.create(request);
    }

    @PutMapping("/academic-offering-cycles/{id}")
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public AcademicOfferingCycleResponse changeTerm(@PathVariable Long id, @Valid @RequestBody UpdateAcademicOfferingCycleRequest request) {
        return changeCycleTerm.change(id, request);
    }

    @PutMapping("/academic-offering-cycles/{id}/course-period")
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public AcademicOfferingCycleResponse changeCoursePeriod(@PathVariable Long id, @Valid @RequestBody UpdateCoursePeriodRequest request) {
        return changeCoursePeriod.changeCoursePeriod(id, request);
    }

    @PutMapping("/academic-offering-cycles/{id}/course-settings")
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public AcademicOfferingCycleResponse changeCourseSettings(@PathVariable Long id, @Valid @RequestBody UpdateCourseEditionRequest request) {
        return changeCourseEditionSettings.changeCourseEditionSettings(id, request);
    }

    @PostMapping("/academic-offering-cycles/{id}/close-registration")
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public AcademicOfferingCycleResponse closeCourseRegistration(@PathVariable Long id, @Valid @RequestBody CloseCourseRegistrationRequest request) {
        return closeRegistration.closeCourseRegistration(id, request.reason());
    }

    @PutMapping("/course-sections/{id}/schedule")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public void replaceDraftSchedule(@PathVariable Long id, @Valid @RequestBody ReplaceSectionScheduleRequest request) {
        replaceDraftSectionSchedule.replaceDraftSectionSchedule(id, request);
    }

    @DeleteMapping("/academic-offering-cycles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public void delete(@PathVariable Long id) {
        deleteCycle.delete(id);
    }

    @GetMapping("/academic-offering-cycles")
    @OpenToAuthenticated
    public List<AcademicOfferingCycleResponse> list(
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) AcademicOfferingCycleStatus status
    ) {
        return listCycles.list(programId, courseId, status);
    }

    @GetMapping("/academic-offering-cycles/{id}")
    @OpenToAuthenticated
    public AcademicOfferingCycleResponse get(@PathVariable Long id) {
        return getCycle.get(id);
    }

    @PostMapping("/academic-offering-cycles/{id}/sections")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public Long createSection(@PathVariable Long id, @Valid @RequestBody CreateCycleSectionRequest request) {
        return createSection.createSection(id, request);
    }

    @PostMapping("/academic-offering-cycles/{id}/submit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public void submit(@PathVariable Long id) {
        submitCycle.submit(id);
    }

    @PostMapping("/academic-offering-cycles/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.review_offering_cycle")
    public void approve(@PathVariable Long id, @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        approveCycle.approve(id, idempotencyKey);
    }

    @PostMapping("/academic-offering-cycles/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.review_offering_cycle")
    public void reject(@PathVariable Long id, @Valid @RequestBody RejectCycleRequest request,
                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        rejectCycle.reject(id, request.reason(), idempotencyKey);
    }

    @GetMapping("/academic-offering-cycles/{id}/sections")
    @OpenToAuthenticated
    public List<CycleSectionResponse> getSections(@PathVariable Long id) {
        return getCycleSections.getSections(id);
    }

    @GetMapping("/academic-offering-cycles/{id}/conflicts")
    @RequiresPermission(code = "academicstructure.read_offering_cycle_conflicts")
    public CycleConflictsResponse getConflicts(@PathVariable Long id) {
        return getCycleConflicts.getConflicts(id);
    }

    @PostMapping("/subject-sections/{id}/modification-request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.request_section_modification")
    public void requestSectionModification(@PathVariable Long id, @Valid @RequestBody ModifySectionRequest request) {
        requestModification.requestModification(id, request);
    }

    @PostMapping("/subject-sections/{id}/modification-request/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.review_section_modification")
    public void approveSectionModification(@PathVariable Long id) {
        approveModification.approveModification(id);
    }

    @PostMapping("/subject-sections/{id}/modification-request/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.review_section_modification")
    public void rejectSectionModification(@PathVariable Long id, @Valid @RequestBody RejectCycleRequest request) {
        rejectModification.rejectModification(id, request.reason());
    }
}
