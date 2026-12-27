package com.red_escuela.backend.feedback.usecase.submission;

import com.red_escuela.backend.feedback.dto.SubmitFeedbackRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public record SubmitFeedbackCommand(SubmitFeedbackRequest request, List<MultipartFile> images) {
}
