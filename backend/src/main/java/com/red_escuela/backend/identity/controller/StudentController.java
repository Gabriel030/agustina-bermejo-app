package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;
import com.red_escuela.backend.identity.dto.RevokePasskeysRequest;
import com.red_escuela.backend.identity.dto.ReactivateStudentRequest;
import com.red_escuela.backend.identity.dto.StudentRecordResponse;
import com.red_escuela.backend.identity.dto.StudentResponse;
import com.red_escuela.backend.identity.dto.StudentSort;
import com.red_escuela.backend.identity.dto.UpdateStudentRequest;
import com.red_escuela.backend.identity.dto.WithdrawStudentRequest;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.api.StudentProgramEnrollmentStatus;
import com.red_escuela.backend.identity.specialist.StudentSearchFilters;
import com.red_escuela.backend.identity.entity.StudentSexFilter;
import com.red_escuela.backend.identity.usecase.student.ExportStudentsCommand;
import com.red_escuela.backend.identity.usecase.student.ExportStudentsUseCase;
import com.red_escuela.backend.identity.usecase.student.GetStudentRecordUseCase;
import com.red_escuela.backend.identity.usecase.student.ListStudentCareerNamesUseCase;
import com.red_escuela.backend.identity.usecase.student.ListStudentCohortCodesUseCase;
import com.red_escuela.backend.identity.usecase.student.ListStudentsCommand;
import com.red_escuela.backend.identity.usecase.student.ListStudentsUseCase;
import com.red_escuela.backend.identity.usecase.student.ReactivateStudentCommand;
import com.red_escuela.backend.identity.usecase.student.ReactivateStudentUseCase;
import com.red_escuela.backend.identity.usecase.student.ListStudentPasskeysUseCase;
import com.red_escuela.backend.identity.usecase.student.ResetStudentPasswordUseCase;
import com.red_escuela.backend.identity.usecase.student.RevokeStudentPasskeysUseCase;
import com.red_escuela.backend.identity.usecase.student.UpdateStudentCommand;
import com.red_escuela.backend.identity.usecase.student.UpdateStudentUseCase;
import com.red_escuela.backend.identity.usecase.student.WithdrawStudentCommand;
import com.red_escuela.backend.identity.usecase.student.WithdrawStudentUseCase;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPersonalDataVisibility;
import com.red_escuela.backend.shared.export.ExportedFileResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.identity.infrastructure.SensitiveFieldVisibility;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/students")
public class StudentController {
    private final ListStudentsUseCase listStudentsUseCase;
    private final GetStudentRecordUseCase getStudentRecordUseCase;
    private final WithdrawStudentUseCase withdrawStudentUseCase;
    private final ResetStudentPasswordUseCase resetStudentPasswordUseCase;
    private final ListStudentPasskeysUseCase listStudentPasskeysUseCase;
    private final RevokeStudentPasskeysUseCase revokeStudentPasskeysUseCase;
    private final ReactivateStudentUseCase reactivateStudentUseCase;
    private final UpdateStudentUseCase updateStudentUseCase;
    private final SensitiveFieldVisibility sensitiveFieldVisibility;
    private final ListStudentCohortCodesUseCase listStudentCohortCodesUseCase;
    private final ListStudentCareerNamesUseCase listStudentCareerNamesUseCase;
    private final ExportStudentsUseCase exportStudentsUseCase;
    private final ExportPersonalDataVisibility exportPersonalDataVisibility;

    public StudentController(ListStudentsUseCase listStudentsUseCase, GetStudentRecordUseCase getStudentRecordUseCase,
                              WithdrawStudentUseCase withdrawStudentUseCase, ResetStudentPasswordUseCase resetStudentPasswordUseCase,
                           ListStudentPasskeysUseCase listStudentPasskeysUseCase,
                           RevokeStudentPasskeysUseCase revokeStudentPasskeysUseCase,
                              ReactivateStudentUseCase reactivateStudentUseCase, UpdateStudentUseCase updateStudentUseCase,
                              SensitiveFieldVisibility sensitiveFieldVisibility,
                              ListStudentCohortCodesUseCase listStudentCohortCodesUseCase,
                              ListStudentCareerNamesUseCase listStudentCareerNamesUseCase,
                              ExportStudentsUseCase exportStudentsUseCase,
                              ExportPersonalDataVisibility exportPersonalDataVisibility) {
        this.listStudentCohortCodesUseCase = listStudentCohortCodesUseCase;
        this.listStudentCareerNamesUseCase = listStudentCareerNamesUseCase;
        this.listStudentsUseCase = listStudentsUseCase;
        this.getStudentRecordUseCase = getStudentRecordUseCase;
        this.withdrawStudentUseCase = withdrawStudentUseCase;
        this.resetStudentPasswordUseCase = resetStudentPasswordUseCase;
        this.listStudentPasskeysUseCase = listStudentPasskeysUseCase;
        this.revokeStudentPasskeysUseCase = revokeStudentPasskeysUseCase;
        this.reactivateStudentUseCase = reactivateStudentUseCase;
        this.updateStudentUseCase = updateStudentUseCase;
        this.sensitiveFieldVisibility = sensitiveFieldVisibility;
        this.exportStudentsUseCase = exportStudentsUseCase;
        this.exportPersonalDataVisibility = exportPersonalDataVisibility;
    }

    @GetMapping
    @RequiresPermission(code = "identity.read_students")
    public PageResponse<StudentResponse> list(
            @RequestParam(required = false) StatusType status,
            @RequestParam(required = false) StudentOnboardingStatus onboardingStatus,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String cohort,
            @RequestParam(defaultValue = "false") boolean withoutCohort,
            @RequestParam(defaultValue = "false") boolean missingDocuments,
            @RequestParam(required = false) String career,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) StudentProgramEnrollmentStatus enrollmentStatus,
            @RequestParam(required = false) Integer ageFrom,
            @RequestParam(required = false) Integer ageTo,
            @RequestParam(required = false) StudentSexFilter sex,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        StudentSearchFilters filters = new StudentSearchFilters(status, onboardingStatus == null ? null : onboardingStatus.name(),
                search, cohort, withoutCohort, missingDocuments, career, programId, enrollmentStatus, ageFrom, ageTo, sex);
        return listStudentsUseCase.list(new ListStudentsCommand(filters, page, size,
                sensitiveFieldVisibility.currentActorSeesStudentWithdrawalReason(), StudentSort.parse(sort)));
    }

    @GetMapping("/cohort-codes")
    @RequiresPermission(code = "identity.read_students")
    public List<String> listCohortCodes() {
        return listStudentCohortCodesUseCase.list();
    }

    @GetMapping("/career-names")
    @RequiresPermission(code = "identity.read_students")
    public List<String> listCareerNames() {
        return listStudentCareerNamesUseCase.list();
    }

    @GetMapping("/export")
    @PreAuthorize("@permissionGate.allows(authentication, 'identity.read_students') and @permissionGate.allows(authentication, 'identity.export_students')")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) StatusType status,
            @RequestParam(required = false) StudentOnboardingStatus onboardingStatus,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String cohort,
            @RequestParam(defaultValue = "false") boolean withoutCohort,
            @RequestParam(defaultValue = "false") boolean missingDocuments,
            @RequestParam(required = false) String career,
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) StudentProgramEnrollmentStatus enrollmentStatus,
            @RequestParam(required = false) Integer ageFrom,
            @RequestParam(required = false) Integer ageTo,
            @RequestParam(required = false) StudentSexFilter sex,
            @RequestParam String format) {
        StudentSearchFilters filters = new StudentSearchFilters(status, onboardingStatus == null ? null : onboardingStatus.name(),
                search, cohort, withoutCohort, missingDocuments, career, programId, enrollmentStatus, ageFrom, ageTo, sex);
        return ExportedFileResponse.of(exportStudentsUseCase.exportStudents(new ExportStudentsCommand(filters,
                ExportFormat.parse(format), exportPersonalDataVisibility.currentActorSeesPersonalData())));
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "identity.read_students")
    public StudentRecordResponse getRecord(@PathVariable Long id) {
        return StudentRecordResponse.from(getStudentRecordUseCase.getRecord(id), sensitiveFieldVisibility.currentActorSeesStudentWithdrawalReason());
    }

    @PutMapping("/{id}")
    @RequiresPermission(code = "identity.withdraw_student")
    public StudentRecordResponse update(@PathVariable Long id, @Valid @RequestBody UpdateStudentRequest request) {
        return updateStudentUseCase.update(new UpdateStudentCommand(id, request, sensitiveFieldVisibility.currentActorSeesStudentWithdrawalReason()));
    }

    @PostMapping("/{id}/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "identity.withdraw_student")
    public void withdraw(@PathVariable Long id, @Valid @RequestBody WithdrawStudentRequest request) {
        withdrawStudentUseCase.withdraw(new WithdrawStudentCommand(id, request));
    }

    @PostMapping("/{id}/reactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "identity.reactivate_student")
    public void reactivate(@PathVariable Long id, @Valid @RequestBody ReactivateStudentRequest request) {
        reactivateStudentUseCase.reactivate(new ReactivateStudentCommand(id, request));
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @RequiresPermission(code = "identity.reset_student_password")
    public void resetPassword(@PathVariable Long id) {
        resetStudentPasswordUseCase.resetPassword(id);
    }


    @GetMapping("/{id}/passkeys")
    @RequiresPermission(code = "identity.passkeys.revoke")
    public PersonPasskeyListResponse listPasskeys(@PathVariable Long id) {
        return listStudentPasskeysUseCase.listPasskeys(id);
    }

    @DeleteMapping("/{id}/passkeys")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "identity.passkeys.revoke")
    public void revokePasskeys(@PathVariable Long id, @Valid @RequestBody RevokePasskeysRequest request) {
        revokeStudentPasskeysUseCase.revokePasskeys(id, request.reason());
    }
}
