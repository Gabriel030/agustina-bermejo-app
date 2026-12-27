package com.red_escuela.backend.feedback.controller;

import com.red_escuela.backend.feedback.domain.FeedbackSubmissionReceipt;
import com.red_escuela.backend.feedback.dto.FeedbackConfigResponse;
import com.red_escuela.backend.feedback.dto.SubmitFeedbackRequest;
import com.red_escuela.backend.feedback.dto.SubmitFeedbackResponse;
import com.red_escuela.backend.feedback.usecase.config.GetFeedbackConfigUseCase;
import com.red_escuela.backend.feedback.usecase.submission.SubmitFeedbackCommand;
import com.red_escuela.backend.feedback.usecase.submission.SubmitFeedbackUseCase;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@RestController
public class FeedbackController {

    private final SubmitFeedbackUseCase submitFeedbackUseCase;
    private final GetFeedbackConfigUseCase getFeedbackConfigUseCase;

    public FeedbackController(SubmitFeedbackUseCase submitFeedbackUseCase, GetFeedbackConfigUseCase getFeedbackConfigUseCase) {
        this.submitFeedbackUseCase = submitFeedbackUseCase;
        this.getFeedbackConfigUseCase = getFeedbackConfigUseCase;
    }

    @GetMapping("/me/feedback-config")
    public FeedbackConfigResponse getFeedbackConfig() {
        return getFeedbackConfigUseCase.getFeedbackConfig();
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "El feedback quedó guardado", content = @Content(schema = @Schema(implementation = SubmitFeedbackResponse.class))),
            @ApiResponse(responseCode = "200", description = "Ya existía un envío idéntico en las últimas 24 horas", content = @Content(schema = @Schema(implementation = SubmitFeedbackResponse.class)))
    })
    @PostMapping(value = "/feedback", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SubmitFeedbackResponse> submitFeedback(@RequestPart("meta") SubmitFeedbackRequest meta,
                                                                 @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        List<MultipartFile> attachedImages = Optional.ofNullable(images).orElseGet(List::of);
        FeedbackSubmissionReceipt receipt = submitFeedbackUseCase.submitFeedback(new SubmitFeedbackCommand(meta, attachedImages));
        HttpStatus status = receipt.alreadyReceived() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(SubmitFeedbackResponse.from(receipt));
    }
}
