package com.red_escuela.backend.analytics.usecase.combinedrisk;

public record ReadCombinedRiskCommand(Long programId, Long termId, int page, int size) {
}
