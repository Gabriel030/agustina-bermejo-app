package com.red_escuela.backend.graduation.certificate.intermediatetitle.controller;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificatePdf;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.IntermediateTitleCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.GetOwnIntermediateTitleCertificatePdfUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.GetOwnPartialTranscriptPdfUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.ListOwnIntermediateTitleCertificateRequestsUseCase;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.RequestIntermediateTitleCertificateCommand;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase.RequestOwnIntermediateTitleCertificateUseCase;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MeIntermediateTitleCertificateController {

    private final RequestOwnIntermediateTitleCertificateUseCase requestUseCase;
    private final ListOwnIntermediateTitleCertificateRequestsUseCase listUseCase;
    private final GetOwnIntermediateTitleCertificatePdfUseCase pdfUseCase;
    private final GetOwnPartialTranscriptPdfUseCase partialTranscriptPdfUseCase;

    public MeIntermediateTitleCertificateController(RequestOwnIntermediateTitleCertificateUseCase requestUseCase,
                                                    ListOwnIntermediateTitleCertificateRequestsUseCase listUseCase,
                                                    GetOwnIntermediateTitleCertificatePdfUseCase pdfUseCase,
                                                    GetOwnPartialTranscriptPdfUseCase partialTranscriptPdfUseCase) {
        this.requestUseCase = requestUseCase;
        this.listUseCase = listUseCase;
        this.pdfUseCase = pdfUseCase;
        this.partialTranscriptPdfUseCase = partialTranscriptPdfUseCase;
    }

    @PostMapping("/me/program-enrollments/{id}/intermediate-titles/{titleId}/certificate-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public IntermediateTitleCertificateRequestResponse request(@PathVariable("id") Long enrollmentId, @PathVariable Long titleId,
                                                                  @RequestParam(defaultValue = "false") boolean includePartialTranscript) {
        return requestUseCase.request(new RequestIntermediateTitleCertificateCommand(enrollmentId, titleId, includePartialTranscript));
    }

    @GetMapping("/me/intermediate-title-certificate-requests")
    public List<IntermediateTitleCertificateRequestResponse> list() {
        return listUseCase.list();
    }

    @GetMapping("/me/intermediate-title-certificates/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        IntermediateTitleCertificatePdf pdf = pdfUseCase.pdfOf(id);
        return pdfResponse(pdf, "certificado-titulo-intermedio-");
    }

    @GetMapping("/me/intermediate-title-certificates/{id}/partial-transcript/pdf")
    public ResponseEntity<byte[]> partialTranscriptPdf(@PathVariable Long id) {
        return pdfResponse(partialTranscriptPdfUseCase.pdfOf(id), "analitico-parcial-");
    }

    private ResponseEntity<byte[]> pdfResponse(IntermediateTitleCertificatePdf pdf, String filenamePrefix) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filenamePrefix + pdf.code() + ".pdf").build().toString())
                .body(pdf.content());
    }
}
