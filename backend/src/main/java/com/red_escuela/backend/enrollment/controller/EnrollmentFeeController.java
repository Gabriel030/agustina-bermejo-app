package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.EnrollmentFeeExemptionResponse;
import com.red_escuela.backend.enrollment.dto.EnrollmentFeeObligationResponse;
import com.red_escuela.backend.enrollment.dto.GrantEnrollmentFeeExemptionRequest;
import com.red_escuela.backend.enrollment.dto.RevokeEnrollmentFeeExemptionRequest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentService;
import com.red_escuela.backend.enrollment.usecase.enrollmentfee.GetEnrollmentFeeStatusUseCase;
import com.red_escuela.backend.enrollment.usecase.enrollmentfee.GrantEnrollmentFeeExemptionUseCase;
import com.red_escuela.backend.enrollment.usecase.enrollmentfee.ListEnrollmentFeeExemptionsUseCase;
import com.red_escuela.backend.enrollment.usecase.enrollmentfee.RevokeEnrollmentFeeExemptionUseCase;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import jakarta.validation.Valid;
import com.red_escuela.backend.enrollment.dto.EnrollmentFeeExemptionPendingAuthorizationResponse;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.HidesAmountsFromPreceptor;
import com.red_escuela.backend.shared.module.RequiresModule;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@HidesAmountsFromPreceptor
public class EnrollmentFeeController {
    private final GrantEnrollmentFeeExemptionUseCase grantUseCase;
    private final RevokeEnrollmentFeeExemptionUseCase revokeUseCase;
    private final ListEnrollmentFeeExemptionsUseCase listUseCase;
    private final GetEnrollmentFeeStatusUseCase statusUseCase;
    private final CurrentStudentService currentStudentService;
    private final ProgramEnrollmentService programEnrollmentService;

    public EnrollmentFeeController(GrantEnrollmentFeeExemptionUseCase grantUseCase, RevokeEnrollmentFeeExemptionUseCase revokeUseCase,
                                   ListEnrollmentFeeExemptionsUseCase listUseCase, GetEnrollmentFeeStatusUseCase statusUseCase,
                                   CurrentStudentService currentStudentService, ProgramEnrollmentService programEnrollmentService) {
        this.grantUseCase = grantUseCase;
        this.revokeUseCase = revokeUseCase;
        this.listUseCase = listUseCase;
        this.statusUseCase = statusUseCase;
        this.currentStudentService = currentStudentService;
        this.programEnrollmentService = programEnrollmentService;
    }

    @PostMapping("/program-enrollments/{id}/enrollment-fee-exemptions")
    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @RequiresPermission(code = "enrollment.grant_enrollment_fee_exemption")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "El director otorgó la exención", content = @Content(schema = @Schema(implementation = EnrollmentFeeExemptionResponse.class))),
            @ApiResponse(responseCode = "202", description = "Un delegado dejó un pedido pendiente de aprobación del director", content = @Content(schema = @Schema(implementation = EnrollmentFeeExemptionPendingAuthorizationResponse.class)))})
    public ResponseEntity<?> grant(@PathVariable Long id, @Valid @RequestBody GrantEnrollmentFeeExemptionRequest request) {
        GrantEnrollmentFeeExemptionUseCase.GrantEnrollmentFeeExemptionResult result = grantUseCase.grant(id, request);
        if (result.isAwaitingAuthorization()) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(new EnrollmentFeeExemptionPendingAuthorizationResponse(result.authorizationRequestId()));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(result.exemption());
    }

    @PostMapping("/enrollment-fee-exemptions/{id}/revoke")
    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @RequiresPermission(code = "enrollment.revoke_enrollment_fee_exemption")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "El director revocó la exención"),
            @ApiResponse(responseCode = "202", description = "Un delegado dejó un pedido de revocación pendiente de aprobación del director", content = @Content(schema = @Schema(implementation = EnrollmentFeeExemptionPendingAuthorizationResponse.class)))})
    public ResponseEntity<?> revoke(@PathVariable Long id, @Valid @RequestBody RevokeEnrollmentFeeExemptionRequest request) {
        Long authorizationRequestId = revokeUseCase.revoke(id, request.notes());
        if (authorizationRequestId != null) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(new EnrollmentFeeExemptionPendingAuthorizationResponse(authorizationRequestId));
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/program-enrollments/{id}/enrollment-fee-exemptions")
    @RequiresPermission(code = "enrollment.read_enrollment_fee")
    public List<EnrollmentFeeExemptionResponse> list(@PathVariable Long id) {
        return listUseCase.list(id);
    }

    @GetMapping("/program-enrollments/{id}/enrollment-fee-status")
    @RequiresPermission(code = "enrollment.read_enrollment_fee")
    public List<EnrollmentFeeObligationResponse> status(@PathVariable Long id) {
        return statusUseCase.get(id);
    }

    @GetMapping("/me/program-enrollments/{id}/enrollment-fee-status")
    public List<EnrollmentFeeObligationResponse> myStatus(@PathVariable Long id) {
        Student student = currentStudentService.resolveCurrentStudent();
        ProgramEnrollment enrollment = programEnrollmentService.get(id);
        if (!enrollment.getStudent().getId().equals(student.getId())) {
            throw new ProgramEnrollmentNotFoundException(id);
        }
        return statusUseCase.get(id);
    }
}
