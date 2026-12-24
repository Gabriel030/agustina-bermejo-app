package com.red_escuela.backend.graduation.certificate.intermediatetitle.usecase;

public record RequestIntermediateTitleCertificateCommand(Long enrollmentId, Long titleId, boolean includePartialTranscript) {
}
