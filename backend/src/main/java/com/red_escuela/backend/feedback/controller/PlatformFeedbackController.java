package com.red_escuela.backend.feedback.controller;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackAttachmentContent;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackCsvExport;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.feedback.dto.AddPlatformFeedbackNoteRequest;
import com.red_escuela.backend.feedback.dto.ChangePlatformFeedbackStatusRequest;
import com.red_escuela.backend.feedback.dto.PlatformFeedbackDetailResponse;
import com.red_escuela.backend.feedback.dto.PlatformFeedbackNoteResponse;
import com.red_escuela.backend.feedback.dto.PlatformFeedbackPageResponse;
import com.red_escuela.backend.feedback.dto.PlatformFeedbackStatusResponse;
import com.red_escuela.backend.feedback.usecase.inbox.AddPlatformFeedbackNoteCommand;
import com.red_escuela.backend.feedback.usecase.inbox.AddPlatformFeedbackNoteUseCase;
import com.red_escuela.backend.feedback.usecase.inbox.ChangePlatformFeedbackStatusCommand;
import com.red_escuela.backend.feedback.usecase.inbox.ChangePlatformFeedbackStatusUseCase;
import com.red_escuela.backend.feedback.usecase.inbox.ExportPlatformFeedbackUseCase;
import com.red_escuela.backend.feedback.usecase.inbox.GetPlatformFeedbackDetailUseCase;
import com.red_escuela.backend.feedback.usecase.inbox.ListPlatformFeedbackCommand;
import com.red_escuela.backend.feedback.usecase.inbox.ListPlatformFeedbackUseCase;
import com.red_escuela.backend.feedback.usecase.inbox.ReadPlatformFeedbackAttachmentCommand;
import com.red_escuela.backend.feedback.usecase.inbox.ReadPlatformFeedbackAttachmentUseCase;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackController {

    private static final String CSV_FILE_NAME = "feedback.csv";
    private static final String TRUNCATED_HEADER = "X-Export-Truncated";
    private static final MediaType CSV_MEDIA_TYPE = MediaType.parseMediaType("text/csv;charset=UTF-8");

    private final ListPlatformFeedbackUseCase listPlatformFeedbackUseCase;
    private final GetPlatformFeedbackDetailUseCase getPlatformFeedbackDetailUseCase;
    private final ReadPlatformFeedbackAttachmentUseCase readPlatformFeedbackAttachmentUseCase;
    private final ChangePlatformFeedbackStatusUseCase changePlatformFeedbackStatusUseCase;
    private final AddPlatformFeedbackNoteUseCase addPlatformFeedbackNoteUseCase;
    private final ExportPlatformFeedbackUseCase exportPlatformFeedbackUseCase;

    public PlatformFeedbackController(ListPlatformFeedbackUseCase listPlatformFeedbackUseCase,
                                      GetPlatformFeedbackDetailUseCase getPlatformFeedbackDetailUseCase,
                                      ReadPlatformFeedbackAttachmentUseCase readPlatformFeedbackAttachmentUseCase,
                                      ChangePlatformFeedbackStatusUseCase changePlatformFeedbackStatusUseCase,
                                      AddPlatformFeedbackNoteUseCase addPlatformFeedbackNoteUseCase,
                                      ExportPlatformFeedbackUseCase exportPlatformFeedbackUseCase) {
        this.listPlatformFeedbackUseCase = listPlatformFeedbackUseCase;
        this.getPlatformFeedbackDetailUseCase = getPlatformFeedbackDetailUseCase;
        this.readPlatformFeedbackAttachmentUseCase = readPlatformFeedbackAttachmentUseCase;
        this.changePlatformFeedbackStatusUseCase = changePlatformFeedbackStatusUseCase;
        this.addPlatformFeedbackNoteUseCase = addPlatformFeedbackNoteUseCase;
        this.exportPlatformFeedbackUseCase = exportPlatformFeedbackUseCase;
    }

    @GetMapping("/platform/feedback")
    public PlatformFeedbackPageResponse listFeedback(@RequestParam(required = false) PlatformFeedbackStatus status,
                                                     @RequestParam(required = false) Long instituteId,
                                                     @RequestParam(required = false) String environment,
                                                     @RequestParam(required = false) String role,
                                                     @RequestParam(required = false) String screenPattern,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                     @RequestParam(name = "q", required = false) String text,
                                                     @RequestParam(required = false) String sort,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        PlatformFeedbackFilter filter = new PlatformFeedbackFilter(status, instituteId, environment, role, screenPattern, from, to, text);
        return PlatformFeedbackPageResponse.of(listPlatformFeedbackUseCase.listPlatformFeedback(new ListPlatformFeedbackCommand(filter, sort, page, size)));
    }

    @ApiResponses(@ApiResponse(responseCode = "200", description = "CSV de lo filtrado, hasta 5000 filas", content = @Content(mediaType = "text/csv", schema = @Schema(type = "string"))))
    @GetMapping("/platform/feedback/export")
    public ResponseEntity<byte[]> exportFeedback(@RequestParam(required = false) PlatformFeedbackStatus status,
                                                 @RequestParam(required = false) Long instituteId,
                                                 @RequestParam(required = false) String environment,
                                                 @RequestParam(required = false) String role,
                                                 @RequestParam(required = false) String screenPattern,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                 @RequestParam(name = "q", required = false) String text) {
        PlatformFeedbackFilter filter = new PlatformFeedbackFilter(status, instituteId, environment, role, screenPattern, from, to, text);
        PlatformFeedbackCsvExport export = exportPlatformFeedbackUseCase.exportPlatformFeedback(filter);
        return ResponseEntity.ok()
                .contentType(CSV_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + CSV_FILE_NAME + "\"")
                .header(TRUNCATED_HEADER, String.valueOf(export.truncated()))
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(export.content());
    }

    @GetMapping("/platform/feedback/{id}")
    public PlatformFeedbackDetailResponse getFeedbackDetail(@PathVariable UUID id) {
        return PlatformFeedbackDetailResponse.of(getPlatformFeedbackDetailUseCase.getPlatformFeedbackDetail(id));
    }

    @ApiResponses(@ApiResponse(responseCode = "200", description = "Bytes de la imagen", content = @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary"))))
    @GetMapping("/platform/feedback/{id}/attachments/{position}")
    public ResponseEntity<byte[]> getFeedbackAttachment(@PathVariable UUID id, @PathVariable int position) {
        PlatformFeedbackAttachmentContent attachment = readPlatformFeedbackAttachmentUseCase.readPlatformFeedbackAttachment(
                new ReadPlatformFeedbackAttachmentCommand(id, position));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(attachment.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(attachment.bytes());
    }

    @PutMapping("/platform/feedback/{id}/status")
    public PlatformFeedbackStatusResponse changeFeedbackStatus(@PathVariable UUID id, @RequestBody ChangePlatformFeedbackStatusRequest request) {
        return PlatformFeedbackStatusResponse.of(changePlatformFeedbackStatusUseCase.changePlatformFeedbackStatus(
                new ChangePlatformFeedbackStatusCommand(id, request.status())));
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "La nota quedó guardada", content = @Content(schema = @Schema(implementation = PlatformFeedbackNoteResponse.class)))
    })
    @PostMapping("/platform/feedback/{id}/notes")
    public ResponseEntity<PlatformFeedbackNoteResponse> addFeedbackNote(@PathVariable UUID id, @RequestBody AddPlatformFeedbackNoteRequest request) {
        PlatformFeedbackNoteResponse note = PlatformFeedbackNoteResponse.of(addPlatformFeedbackNoteUseCase.addPlatformFeedbackNote(
                new AddPlatformFeedbackNoteCommand(id, request.body())));
        return ResponseEntity.status(HttpStatus.CREATED).body(note);
    }
}
