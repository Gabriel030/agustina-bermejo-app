package com.red_escuela.backend.platform.model;

import java.time.Duration;

public record PanelUploadReply(int statusCode, Duration retryAfter) {
}
