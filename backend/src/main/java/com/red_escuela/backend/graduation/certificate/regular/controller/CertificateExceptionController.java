package com.red_escuela.backend.graduation.certificate.regular.controller;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionSummaryResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.DecideCertificateExceptionRequest;
import com.red_escuela.backend.graduation.certificate.regular.dto.RequestCertificateExceptionRequest;
import com.red_escuela.backend.graduation.certificate.regular.entity.CertificateExceptionStatus;
import com.red_escuela.backend.graduation.certificate.regular.usecase.ApproveCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.CreateDirectCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.GetCertificateExceptionSummaryUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.GetCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.ListCertificateExceptionsUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.RejectCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.RequestCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.WithdrawCertificateExceptionUseCase;
import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/certificate-exceptions")
public class CertificateExceptionController {

    private static final String VIEW_ALL_PERMISSION = "certificate.exceptions_view_all";

    private final RequestCertificateExceptionUseCase requestUseCase;
    private final ApproveCertificateExceptionUseCase approveUseCase;
    private final RejectCertificateExceptionUseCase rejectUseCase;
    private final WithdrawCertificateExceptionUseCase withdrawUseCase;
    private final ListCertificateExceptionsUseCase listUseCase;
    private final GetCertificateExceptionUseCase getUseCase;
    private final CreateDirectCertificateExceptionUseCase createDirectUseCase;
    private final GetCertificateExceptionSummaryUseCase summaryUseCase;
    private final PermissionGate permissionGate;

    public CertificateExceptionController(RequestCertificateExceptionUseCase requestUseCase,
                                          ApproveCertificateExceptionUseCase approveUseCase,
                                          RejectCertificateExceptionUseCase rejectUseCase,
                                          WithdrawCertificateExceptionUseCase withdrawUseCase,
                                          ListCertificateExceptionsUseCase listUseCase, GetCertificateExceptionUseCase getUseCase,
                                          CreateDirectCertificateExceptionUseCase createDirectUseCase,
                                          GetCertificateExceptionSummaryUseCase summaryUseCase,
                                          PermissionGate permissionGate) {
        this.requestUseCase = requestUseCase;
        this.approveUseCase = approveUseCase;
        this.rejectUseCase = rejectUseCase;
        this.withdrawUseCase = withdrawUseCase;
        this.listUseCase = listUseCase;
        this.getUseCase = getUseCase;
        this.createDirectUseCase = createDirectUseCase;
        this.summaryUseCase = summaryUseCase;
        this.permissionGate = permissionGate;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "certificate.exceptions_request")
    public CertificateExceptionResponse request(@Valid @RequestBody RequestCertificateExceptionRequest request) {
        return requestUseCase.request(request);
    }

    @PostMapping("/direct")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "certificate.exceptions_create_direct")
    public CertificateExceptionResponse createDirect(@Valid @RequestBody RequestCertificateExceptionRequest request) {
        return createDirectUseCase.create(request);
    }

    @GetMapping
    @RequiresPermission(code = "certificate.exceptions_view")
    public List<CertificateExceptionResponse> list(Authentication authentication, @RequestParam(required = false) Long studentId,
                                                   @RequestParam(required = false) CertificateExceptionStatus status) {
        return listUseCase.list(canViewAll(authentication), studentId, status);
    }

    @GetMapping("/summary")
    @RequiresPermission(code = "certificate.exceptions_view")
    public CertificateExceptionSummaryResponse summary(Authentication authentication) {
        return summaryUseCase.summary(canViewAll(authentication));
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "certificate.exceptions_view")
    public CertificateExceptionResponse get(Authentication authentication, @PathVariable Long id) {
        return getUseCase.get(id, canViewAll(authentication));
    }

    @PostMapping("/{id}/approve")
    @RequiresPermission(code = "certificate.exceptions_approve")
    public CertificateExceptionResponse approve(@PathVariable Long id, @Valid @RequestBody DecideCertificateExceptionRequest request) {
        return approveUseCase.approve(id, request.reason());
    }

    @PostMapping("/{id}/reject")
    @RequiresPermission(code = "certificate.exceptions_reject")
    public CertificateExceptionResponse reject(@PathVariable Long id, @Valid @RequestBody DecideCertificateExceptionRequest request) {
        return rejectUseCase.reject(id, request.reason());
    }

    @PostMapping("/{id}/withdraw")
    @RequiresPermission(code = "certificate.exceptions_withdraw")
    public CertificateExceptionResponse withdraw(@PathVariable Long id) {
        return withdrawUseCase.withdraw(id);
    }

    private boolean canViewAll(Authentication authentication) {
        return permissionGate.allows(authentication, VIEW_ALL_PERMISSION);
    }
}
