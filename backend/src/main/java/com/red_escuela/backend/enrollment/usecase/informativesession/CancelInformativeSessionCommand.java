package com.red_escuela.backend.enrollment.usecase.informativesession;

public record CancelInformativeSessionCommand(Long sessionId, String reason) {
}
