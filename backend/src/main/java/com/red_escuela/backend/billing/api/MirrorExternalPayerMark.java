package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.shared.domain.DocumentType;

public record MirrorExternalPayerMark(DocumentType documentType, String documentNumber, String programName, String reason) {
}
