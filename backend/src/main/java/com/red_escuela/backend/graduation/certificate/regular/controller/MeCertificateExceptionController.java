package com.red_escuela.backend.graduation.certificate.regular.controller;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.dto.RequestOwnCertificateExceptionRequest;
import com.red_escuela.backend.graduation.certificate.regular.usecase.GetOwnCertificateExceptionUseCase;
import com.red_escuela.backend.graduation.certificate.regular.usecase.RequestOwnCertificateExceptionUseCase;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeCertificateExceptionController {

    private final RequestOwnCertificateExceptionUseCase requestUseCase;
    private final GetOwnCertificateExceptionUseCase getUseCase;

    public MeCertificateExceptionController(RequestOwnCertificateExceptionUseCase requestUseCase,
                                            GetOwnCertificateExceptionUseCase getUseCase) {
        this.requestUseCase = requestUseCase;
        this.getUseCase = getUseCase;
    }

    @PostMapping("/me/certificate-exceptions")
    @ResponseStatus(HttpStatus.CREATED)
    public CertificateExceptionResponse request(@Valid @RequestBody RequestOwnCertificateExceptionRequest request) {
        return requestUseCase.request(request);
    }

    @GetMapping("/me/certificate-exceptions")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Último pedido de excepción de la inscripción",
                    content = @Content(schema = @Schema(implementation = CertificateExceptionResponse.class))),
            @ApiResponse(responseCode = "204", description = "La inscripción no tiene pedidos de excepción", content = @Content)})
    public ResponseEntity<CertificateExceptionResponse> latest(@RequestParam Long enrollmentId) {
        return getUseCase.latestOf(enrollmentId).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }
}
