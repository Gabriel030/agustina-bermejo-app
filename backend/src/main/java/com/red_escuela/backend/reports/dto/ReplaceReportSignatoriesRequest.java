package com.red_escuela.backend.reports.dto;

import org.springframework.lang.Nullable;

public record ReplaceReportSignatoriesRequest(@Nullable Long firstSignatoryId, @Nullable Long secondSignatoryId) {
}
