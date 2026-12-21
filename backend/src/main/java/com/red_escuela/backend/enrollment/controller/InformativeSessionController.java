package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantResponse;
import com.red_escuela.backend.enrollment.dto.CancelInformativeSessionRequest;
import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantsExport;
import com.red_escuela.backend.enrollment.dto.InformativeSessionResponse;
import com.red_escuela.backend.enrollment.dto.SaveInformativeSessionRequest;
import com.red_escuela.backend.enrollment.dto.SetInformativeSessionAttendanceRequest;
import com.red_escuela.backend.enrollment.usecase.informativesession.CancelInformativeSessionCommand;
import com.red_escuela.backend.enrollment.usecase.informativesession.CancelInformativeSessionUseCase;
import com.red_escuela.backend.enrollment.usecase.informativesession.CreateInformativeSessionUseCase;
import com.red_escuela.backend.enrollment.usecase.informativesession.ListInformativeSessionRegistrantsUseCase;
import com.red_escuela.backend.enrollment.usecase.informativesession.PassInformativeSessionRegistrantToFunnelUseCase;
import com.red_escuela.backend.enrollment.usecase.informativesession.ResendInformativeSessionRegistrantEmailVerificationUseCase;
import com.red_escuela.backend.enrollment.usecase.informativesession.SetInformativeSessionAttendanceUseCase;
import com.red_escuela.backend.enrollment.usecase.informativesession.UpdateInformativeSessionCommand;
import com.red_escuela.backend.enrollment.usecase.informativesession.UpdateInformativeSessionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/informative-sessions")
public class InformativeSessionController {


    private final CreateInformativeSessionUseCase createInformativeSessionUseCase;
    private final UpdateInformativeSessionUseCase updateInformativeSessionUseCase;
    private final CancelInformativeSessionUseCase cancelInformativeSessionUseCase;
    private final ListInformativeSessionRegistrantsUseCase listInformativeSessionRegistrantsUseCase;
    private final ResendInformativeSessionRegistrantEmailVerificationUseCase resendRegistrantEmailVerificationUseCase;
    private final SetInformativeSessionAttendanceUseCase setInformativeSessionAttendanceUseCase;
    private final PassInformativeSessionRegistrantToFunnelUseCase passRegistrantToFunnelUseCase;

    public InformativeSessionController(CreateInformativeSessionUseCase createInformativeSessionUseCase,
                                        UpdateInformativeSessionUseCase updateInformativeSessionUseCase,
                                        CancelInformativeSessionUseCase cancelInformativeSessionUseCase,
                                        ListInformativeSessionRegistrantsUseCase listInformativeSessionRegistrantsUseCase,
                                        ResendInformativeSessionRegistrantEmailVerificationUseCase resendRegistrantEmailVerificationUseCase,
                                        SetInformativeSessionAttendanceUseCase setInformativeSessionAttendanceUseCase,
                                        PassInformativeSessionRegistrantToFunnelUseCase passRegistrantToFunnelUseCase) {
        this.createInformativeSessionUseCase = createInformativeSessionUseCase;
        this.updateInformativeSessionUseCase = updateInformativeSessionUseCase;
        this.cancelInformativeSessionUseCase = cancelInformativeSessionUseCase;
        this.listInformativeSessionRegistrantsUseCase = listInformativeSessionRegistrantsUseCase;
        this.resendRegistrantEmailVerificationUseCase = resendRegistrantEmailVerificationUseCase;
        this.setInformativeSessionAttendanceUseCase = setInformativeSessionAttendanceUseCase;
        this.passRegistrantToFunnelUseCase = passRegistrantToFunnelUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "informative_session.manage")
    public InformativeSessionResponse create(@Valid @RequestBody SaveInformativeSessionRequest request) {
        return createInformativeSessionUseCase.create(request);
    }

    @PutMapping("/{id}")
    @RequiresPermission(code = "informative_session.manage")
    public InformativeSessionResponse update(@PathVariable Long id, @Valid @RequestBody SaveInformativeSessionRequest request) {
        return updateInformativeSessionUseCase.update(new UpdateInformativeSessionCommand(id, request));
    }

    @PostMapping("/{id}/cancel")
    @RequiresPermission(code = "informative_session.manage")
    public InformativeSessionResponse cancel(@PathVariable Long id,
                                             @Valid @RequestBody(required = false) CancelInformativeSessionRequest request) {
        return cancelInformativeSessionUseCase.cancel(new CancelInformativeSessionCommand(id, request == null ? null : request.reason()));
    }

    @GetMapping("/{id}/registrants")
    @RequiresPermission(code = "informative_session.manage")
    public List<InformativeSessionRegistrantResponse> registrants(@PathVariable Long id) {
        return listInformativeSessionRegistrantsUseCase.list(id);
    }

    @GetMapping("/{id}/registrants.csv")
    @RequiresPermission(code = "informative_session.manage")
    @ApiResponse(responseCode = "200", content = @Content(mediaType = "text/csv", schema = @Schema(type = "string")))
    public ResponseEntity<byte[]> exportRegistrants(@PathVariable Long id) {
        InformativeSessionRegistrantsExport export = listInformativeSessionRegistrantsUseCase.export(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(export.filename()).build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(export.content());
    }

    @PostMapping("/{id}/registrants/{registrantId}/email-verification/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "informative_session.manage")
    public void resendEmailVerification(@PathVariable Long id, @PathVariable Long registrantId) {
        resendRegistrantEmailVerificationUseCase.resend(id, registrantId);
    }

    @PutMapping("/{id}/registrants/{registrantId}/attendance")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "informative_session.manage")
    public void setAttendance(@PathVariable Long id, @PathVariable Long registrantId,
                              @Valid @RequestBody SetInformativeSessionAttendanceRequest request) {
        setInformativeSessionAttendanceUseCase.setAttendance(id, registrantId, request.attended());
    }

    @PostMapping("/{id}/registrants/{registrantId}/prospect")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "informative_session.manage")
    public void passToFunnel(@PathVariable Long id, @PathVariable Long registrantId) {
        passRegistrantToFunnelUseCase.pass(id, registrantId);
    }
}
