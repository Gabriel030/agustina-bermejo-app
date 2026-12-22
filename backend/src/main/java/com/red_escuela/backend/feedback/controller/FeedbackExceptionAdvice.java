package com.red_escuela.backend.feedback.controller;

import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTypeUnsupportedException;
import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = FeedbackController.class)
public class FeedbackExceptionAdvice {

    @ExceptionHandler(FeedbackAttachmentTypeUnsupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ErrorCodeResponse handleAttachmentTypeUnsupported(FeedbackAttachmentTypeUnsupportedException exception) {
        return ErrorCodeResponse.of(exception);
    }
}
