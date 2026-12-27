package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.UnsupportedMediaTypeException;

public class FeedbackAttachmentTypeUnsupportedException extends UnsupportedMediaTypeException {
    public FeedbackAttachmentTypeUnsupportedException() {
        super("Las imágenes de feedback solo pueden ser JPEG o PNG");
    }
}
