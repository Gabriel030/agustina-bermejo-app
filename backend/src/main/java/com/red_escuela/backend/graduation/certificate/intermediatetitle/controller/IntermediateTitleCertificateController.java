package com.red_escuela.backend.graduation.certificate.intermediatetitle.controller;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.RejectIntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.RevokeIntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.ApproveIntermediateTitleCertificateRequestUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.GetIntermediateTitleCertificatePdfUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.GetPartialTranscriptPdfUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.ListIntermediateTitleCertificateRequestsUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.RejectIntermediateTitleCertificateRequestUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.RequestIntermediateTitleCertificateCommand;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.RequestIntermediateTitleCertificateForStudentUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.RevokeIntermediateTitleCertificateUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class IntermediateTitleCertificateController {

    private static final String PERMISSION = "graduation.issue_intermediate_title_certificates";

    private final RequestIntermediateTitleCertificateForStudentUseCase requestUseCase;
    private final ListIntermediateTitleCertificateRequestsUseCase listUseCase;
    private final ApproveIntermediateTitleCertificateRequestUseCase approveUseCase;
    private final RejectIntermediateTitleCertificateRequestUseCase rejectUseCase;
    private final RevokeIntermediateTitleCertificateUseCase revokeUseCase;
    private final GetIntermediateTitleCertificatePdfUseCase pdfUseCase;
    private final GetPartialTranscriptPdfUseCase partialTranscriptPdfUseCase;

    public IntermediateTitleCertificateController(RequestIntermediateTitleCertificateForStudentUseCase requestUseCase,
                                                  ListIntermediateTitleCertificateRequestsUseCase listUseCase,
                                                  ApproveIntermediateTitleCertificateRequestUseCase approveUseCase,
                                                  RejectIntermediateTitleCertificateRequestUseCase rejectUseCase,
                                                  RevokeIntermediateTitleCertificateUseCase revokeUseCase,
                                                  GetIntermediateTitleCertificatePdfUseCase pdfUseCase,
                                                  GetPartialTranscriptPdfUseCase partialTranscriptPdfUseCase) {
        this.requestUseCase = requestUseCase;
        this.listUseCase = listUseCase;
        this.approveUseCase = approveUseCase;
        this.rejectUseCase = rejectUseCase;
        this.revokeUseCase = revokeUseCase;
        this.pdfUseCase = pdfUseCase;
        this.partialTranscriptPdfUseCase = partialTranscriptPdfUseCase;
    }

    @PostMapping("/program-enrollments/{id}/intermediate-titles/{titleId}/certificate-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = PERMISSION)
    public IntermediateTitleCertificateRequestResponse request(@PathVariable("id") Long enrollmentId, @PathVariable Long titleId,
                                                               @RequestParam(defaultValue = "false") boolean includePartialTranscript) {
        return requestUseCase.request(new RequestIntermediateTitleCertificateCommand(enrollmentId, titleId, includePartialTranscript));
    }

    @GetMapping("/intermediate-title-certificate-requests")
    @RequiresPermission(code = PERMISSION)
    public List<IntermediateTitleCertificateRequestResponse> list(@RequestParam(required = false) IntermediateTitleCertificateRequestStatus status) {
        return listUseCase.list(status);
    }

    @PostMapping("/intermediate-title-certificate-requests/{id}/approve")
    @RequiresPermission(code = PERMISSION)
    public IntermediateTitleCertificateResponse approve(@PathVariable Long id) {
        return approveUseCase.approve(id);
    }

    @PostMapping("/intermediate-title-certificate-requests/{id}/reject")
    @RequiresPermission(code = PERMISSION)
    public IntermediateTitleCertificateRequestResponse reject(@PathVariable Long id,
                                                              @Valid @RequestBody RejectIntermediateTitleCertificateRequest request) {
        return rejectUseCase.reject(id, request.reason());
    }

    @PostMapping("/intermediate-title-certificates/{id}/revoke")
    @RequiresPermission(code = PERMISSION)
    public IntermediateTitleCertificateResponse revoke(@PathVariable Long id,
                                                       @Valid @RequestBody RevokeIntermediateTitleCertificateRequest request) {
        return revokeUseCase.revoke(id, request.reason());
    }

    @GetMapping("/intermediate-title-certificates/{id}/pdf")
    @RequiresPermission(code = PERMISSION)
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        IntermediateTitleCertificatePdf pdf = pdfUseCase.pdfOf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("certificado-titulo-intermedio-" + pdf.code() + ".pdf").build().toString())
                .body(pdf.content());
    }

    @GetMapping("/intermediate-title-certificates/{id}/partial-transcript/pdf")
    @RequiresPermission(code = PERMISSION)
    public ResponseEntity<byte[]> partialTranscriptPdf(@PathVariable Long id) {
        IntermediateTitleCertificatePdf pdf = partialTranscriptPdfUseCase.pdfOf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("analitico-parcial-" + pdf.code() + ".pdf").build().toString())
                .body(pdf.content());
    }
}
