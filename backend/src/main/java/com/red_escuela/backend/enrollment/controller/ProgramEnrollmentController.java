package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.AdvanceBillingYearRequest;
import com.red_escuela.backend.enrollment.dto.CreateProgramEnrollmentRequest;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;
import com.red_escuela.backend.enrollment.dto.ProgramProgressResponse;
import com.red_escuela.backend.enrollment.dto.SubjectAttendanceSummaryResponse;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentService;
import com.red_escuela.backend.enrollment.usecase.ChangeEnrollmentBillingYear;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProgramEnrollmentController {
    private final ProgramEnrollmentService programEnrollmentService;
    private final CurrentPersonService currentPersonService;
    private final ChangeEnrollmentBillingYear changeBillingYear;

    public ProgramEnrollmentController(ProgramEnrollmentService programEnrollmentService, CurrentPersonService currentPersonService,
                                       ChangeEnrollmentBillingYear changeBillingYear) {
        this.changeBillingYear = changeBillingYear;
        this.programEnrollmentService = programEnrollmentService;
        this.currentPersonService = currentPersonService;
    }

    @PostMapping("/students/{id}/program-enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "enrollment.create_program_enrollment")
    public ProgramEnrollmentResponse enroll(@PathVariable Long id, @Valid @RequestBody CreateProgramEnrollmentRequest request) {
        return ProgramEnrollmentResponse.from(programEnrollmentService.enroll(id, request));
    }

    @GetMapping("/students/{id}/program-enrollments")
    @RequiresPermission(code = "enrollment.read_program_enrollments")
    public List<ProgramEnrollmentResponse> listByStudent(@PathVariable Long id) {
        return programEnrollmentService.listByStudent(id).stream().map(ProgramEnrollmentResponse::from).toList();
    }

    @GetMapping("/program-enrollments/{id}")
    @RequiresPermission(code = "enrollment.read_program_enrollments")
    public ProgramEnrollmentResponse get(@PathVariable Long id) {
        return ProgramEnrollmentResponse.from(programEnrollmentService.get(id));
    }

    @GetMapping("/program-enrollments/{id}/progress")
    @RequiresPermission(code = "enrollment.read_program_enrollments")
    public ProgramProgressResponse getProgress(@PathVariable Long id) {
        return programEnrollmentService.calculateProgress(id);
    }

    @GetMapping("/program-enrollments/{id}/attendance-summary")
    @RequiresPermission(code = "enrollment.read_program_enrollments")
    public List<SubjectAttendanceSummaryResponse> getAttendanceSummary(@PathVariable Long id) {
        return programEnrollmentService.attendanceSummaryBySubject(id);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/program-enrollments/{id}/advance-billing-year")
    @RequiresPermission(code = "enrollment.advance_billing_year")
    public ProgramEnrollmentResponse advanceAcademicYear(@PathVariable Long id, @Valid @RequestBody AdvanceBillingYearRequest request) {
        return changeBillingYear.change(id, request.templateId());
    }
}
